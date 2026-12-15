/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.concurrent;

import cn.harryh.arkpets.utils.Logger;

import java.io.*;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static cn.harryh.arkpets.Const.petHostOpenTimeoutMillis;
import static cn.harryh.arkpets.Const.petHostPorts;


/** The channel the launcher uses to ask the running pet process (the "host") to open one more pet.
 * <p>
 * [Single-process] Before, the launcher started a new Java process for every pet, so it needed no such channel.
 * Now all the pets live in one process: the first launch starts that process, and the next launches send it a
 * request through this channel instead. It is a separate channel from the tray one ({@link SocketServer}), so
 * that each one keeps a single job.
 * <p>
 * The protocol is one text line per connection, answered with one text line:
 * <ul>
 *     <li>{@code HELLO} is answered with {@code ARKPETS_PET_HOST}, to tell a host apart from another program.</li>
 *     <li>{@code OPEN<TAB><config path>} (the path may be empty) is answered with {@code OPENED} once the pet
 *     has been created, or with {@code FAILED<TAB><message>}.</li>
 * </ul>
 * Only the loopback address is used, so other computers cannot open pets.
 */
public final class PetHostChannel {
    private static final String HELLO = "HELLO";
    private static final String HELLO_ANSWER = "ARKPETS_PET_HOST";
    private static final String OPEN = "OPEN";
    private static final String OPENED = "OPENED";
    private static final String FAILED = "FAILED";
    private static final int connectTimeoutMillis = 300;

    private PetHostChannel() {
    }

    /** What the host does when the launcher asks for a pet. */
    public interface OpenPetHandler {
        /** Opens a pet with the given config file.
         * @param configFile The config file to read, or {@code null} for the default one.
         * @return A future completed once the pet has been created, or completed exceptionally if it failed.
         */
        CompletableFuture<Void> openPet(File configFile);
    }


    /** The server side, running in the pet process. */
    public static final class Server {
        private final OpenPetHandler handler;
        private ServerSocket serverSocket;
        private volatile boolean running = false;

        /** @param handler What to do when the launcher asks for a pet. */
        public Server(OpenPetHandler handler) {
            this.handler = handler;
        }

        /** Starts listening on the first free port of {@link cn.harryh.arkpets.Const#petHostPorts}.
         * @return Whether the server could start.
         */
        public synchronized boolean start() {
            if (running)
                return true;
            for (int port : petHostPorts) {
                try {
                    ServerSocket socket = new ServerSocket();
                    socket.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), port));
                    serverSocket = socket;
                    running = true;
                    Thread listener = new Thread(this::listen, "PetHost-Listener");
                    listener.setDaemon(true);
                    listener.start();
                    Logger.info("PetHost", "Listening for launch requests on port " + port);
                    return true;
                } catch (IOException ignored) {
                    // The port is busy, try the next one.
                }
            }
            Logger.warn("PetHost", "No port is available, so the launcher will start a new process for every pet");
            return false;
        }

        /** Stops listening. Requests received after this are refused, so the launcher starts a new process. */
        public synchronized void stop() {
            running = false;
            if (serverSocket != null) {
                try {
                    serverSocket.close();
                } catch (IOException ignored) {
                }
            }
        }

        private void listen() {
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    Thread worker = new Thread(() -> serve(socket), "PetHost-Request");
                    worker.setDaemon(true);
                    worker.start();
                } catch (IOException e) {
                    if (running)
                        Logger.warn("PetHost", "Failed to accept a launch request: " + e);
                }
            }
        }

        private void serve(Socket socket) {
            try (socket;
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
                socket.setSoTimeout(connectTimeoutMillis * 10);
                String request = in.readLine();
                if (request == null)
                    return;
                if (request.equals(HELLO)) {
                    out.println(HELLO_ANSWER);
                } else if (request.startsWith(OPEN)) {
                    if (!running) {
                        out.println(FAILED + "\tThe pet process is shutting down");
                        return;
                    }
                    String path = request.length() > OPEN.length() + 1 ? request.substring(OPEN.length() + 1) : "";
                    File configFile = path.isEmpty() ? null : new File(path);
                    Logger.info("PetHost", "Received a request to open a pet");
                    try {
                        handler.openPet(configFile).get(petHostOpenTimeoutMillis, TimeUnit.MILLISECONDS);
                        out.println(OPENED);
                    } catch (Exception e) {
                        Throwable cause = e.getCause() != null ? e.getCause() : e;
                        Logger.warn("PetHost", "Failed to open the requested pet: " + cause);
                        out.println(FAILED + "\t" + String.valueOf(cause).replace('\n', ' '));
                    }
                }
            } catch (IOException e) {
                Logger.warn("PetHost", "A launch request was interrupted: " + e);
            }
        }
    }


    /** The answer of the host to a request of the launcher. */
    public enum Result {
        /** No pet process is running, so the launcher must start one. */
        NO_HOST,
        /** The pet has been opened in the running pet process. */
        OPENED,
        /** The pet process received the request but could not open the pet. */
        FAILED
    }

    /** The answer of the host, with the error message when it failed. */
    public record Answer(Result result, String message) {
    }

    /** The client side, used by the launcher. */
    public static final class Client {
        private Client() {
        }

        /** Checks whether a pet process is listening. */
        public static boolean isHostRunning() {
            for (int port : petHostPorts) {
                String answer = exchange(port, HELLO, connectTimeoutMillis * 3);
                if (HELLO_ANSWER.equals(answer))
                    return true;
            }
            return false;
        }

        /** Asks the running pet process to open a pet.
         * @param configFile The config file the pet must read, or {@code null} for the default one.
         * @return The answer of the host; {@link Result#NO_HOST} if no host is running.
         */
        public static Answer requestOpen(File configFile) {
            for (int port : petHostPorts) {
                if (!HELLO_ANSWER.equals(exchange(port, HELLO, connectTimeoutMillis * 3)))
                    continue;
                String path = configFile == null ? "" : configFile.getAbsolutePath();
                String answer = exchange(port, OPEN + "\t" + path, petHostOpenTimeoutMillis + 5000);
                if (OPENED.equals(answer))
                    return new Answer(Result.OPENED, null);
                if (answer != null && answer.startsWith(FAILED)) {
                    String message = answer.length() > FAILED.length() + 1 ? answer.substring(FAILED.length() + 1) : "";
                    // A host that is shutting down refuses requests; a new process can still be started.
                    if (message.contains("shutting down"))
                        return new Answer(Result.NO_HOST, message);
                    return new Answer(Result.FAILED, message);
                }
                return new Answer(Result.FAILED, "The pet process did not answer in time");
            }
            return new Answer(Result.NO_HOST, null);
        }

        private static String exchange(int port, String request, int readTimeoutMillis) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), connectTimeoutMillis);
                socket.setSoTimeout(readTimeoutMillis);
                PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out.println(request);
                return in.readLine();
            } catch (IOException e) {
                return null;
            }
        }
    }
}
