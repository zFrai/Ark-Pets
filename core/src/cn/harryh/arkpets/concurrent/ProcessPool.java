/** Copyright (c) 2022-2026, Harry Huang, Half Nothing
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.concurrent;

import cn.harryh.arkpets.telemetry.wal.WalExceptionCodec;
import cn.harryh.arkpets.telemetry.wal.WalReader;
import cn.harryh.arkpets.telemetry.wal.WalRecord;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;


/** The thread pool of the launcher, which also starts the external processes (the pet process) and waits for them.
 * Its threads are daemon threads, so they never keep the launcher alive.
 */
public final class ProcessPool implements Executor {
    private final ExecutorService executorService =
            new ThreadPoolExecutor(20,
                    Integer.MAX_VALUE,
                    60L,
                    TimeUnit.SECONDS,
                    new SynchronousQueue<>(),
                    r -> {
                        Thread thread = Executors.defaultThreadFactory().newThread(r);
                        thread.setDaemon(true);
                        return thread;
                    });

    // [Single-process] The processes started by this pool that are still running, so that the launcher can
    // close the pet process when it exits (the pets must not outlive the launcher by default).
    private final java.util.Set<Process> liveProcesses = ConcurrentHashMap.newKeySet();

    private static volatile ProcessPool instance = null;

    /** Gets the single instance of the pool, creating it on first use. */
    public static ProcessPool getInstance() {
        if (instance == null)
            synchronized (ProcessPool.class) {
                if (instance == null)
                    instance = new ProcessPool();
            }
        return instance;
    }

    private ProcessPool() {
    }

    @Override
    public void execute(Runnable task) {
        try {
            executorService.submit(task);
        } catch (RejectedExecutionException ignored) {
        }
    }

    /** Waits for the started processes to end by themselves, then forcibly ends those still running.
     * [Single-process] Used when the launcher exits: the pets are first asked to close nicely through the tray
     * channel, and this makes sure the pet process does not stay behind if that request did not reach it.
     * @param graceMillis How long to wait before forcing.
     */
    public void destroyAll(long graceMillis) {
        long deadline = System.currentTimeMillis() + graceMillis;
        for (Process process : liveProcesses) {
            try {
                long left = Math.max(0, deadline - System.currentTimeMillis());
                if (!process.waitFor(left, TimeUnit.MILLISECONDS))
                    process.destroy();
            } catch (InterruptedException e) {
                process.destroy();
            }
        }
    }

    /** Stops accepting new tasks. Running tasks are not interrupted. */
    public void shutdown() {
        executorService.shutdown();
    }

    /** Starts a process with the given command line, inheriting the I/O of this process.
     * @param command The command and its arguments.
     * @return A future completed with the exit code once the process ends.
     */
    public Future<ProcessResult> submit(List<String> command) {
        FutureTask<ProcessResult> task = new FutureTask<>(() -> {
            // Process execution
            ProcessBuilder builder = new ProcessBuilder(command);
            Process process = builder.inheritIO().start();
            liveProcesses.add(process);
            int exitValue;
            try {
                exitValue = process.waitFor();
            } finally {
                liveProcesses.remove(process);
            }
            return new ProcessResult(exitValue, process.pid());
        });
        executorService.submit(task);
        return task;
    }

    /** Starts a new JVM that runs the main method of the given class, with the same Java and classpath as this one.
     * @param clazz The class with the main method.
     * @param jvmArgs The JVM options, e.g. the heap size.
     * @param args The arguments of the main method.
     * @return A future completed with the exit code once the process ends.
     */
    public Future<ProcessResult> submit(Class<?> clazz, List<String> jvmArgs, List<String> args) {
        // Attributes preparation
        String javaHome = System.getProperty("java.home");
        String javaBin = javaHome + File.separator + "bin" + File.separator + "java";
        String classpath = System.getProperty("java.class.path");
        String className = clazz.getName();
        // Command preparation
        List<String> command = new ArrayList<>();
        command.add(javaBin);
        command.addAll(jvmArgs);
        command.add("-cp");
        command.add(classpath);
        command.add(className);
        command.addAll(args);
        return submit(command);
    }


    /** The result of an ended process.
     * @param exitValue The exit code.
     * @param processId The id the process had.
     */
    public record ProcessResult(int exitValue, long processId) {
        /** Whether the process ended normally (exit code 0). */
        public boolean isSuccess() {
            return exitValue == 0;
        }

        /** Converts a failure into an exception, which carries the crash details the process wrote, if any.
         * @return The exception, or {@code null} if the process succeeded.
         */
        public UnexpectedExitCodeException toException() {
             if (isSuccess())
                return null;
            return new UnexpectedExitCodeException(exitValue, processId);
        }
    }


    /** Thrown when a process ends with a non-zero exit code. Its cause is the exception the process recorded in its
     * telemetry write-ahead log before crashing, if any.
     */
    public static class UnexpectedExitCodeException extends Exception {
        private final int exitCode;
        private final long processId;

        /** @param exitCode The exit code.
         * @param processId The id of the process, used to find its log.
         */
        public UnexpectedExitCodeException(int exitCode, long processId) {
            this.exitCode = exitCode;
            this.processId = processId;
            Exception process = getProcessException();
            if (process != null) {
                this.initCause(getProcessException());
            }
        }

        @Override
        public String getMessage() {
            return "The process exited with a non-zero exit code: " + exitCode;
        }

        /** Gets the id the process had. */
        public long getProcessId() {
            return processId;
        }

        private Exception getProcessException() {
            try (WalReader reader = WalReader.open(processId)) {
                for (WalRecord record : reader.readAll()) {
                    if (record.type().equals(WalExceptionCodec.INSTANCE.type()))
                        return WalExceptionCodec.INSTANCE.decode(record.payload());
                }
            } catch (IOException ignored) {
            }
            return null;
        }
    }
}
