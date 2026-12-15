/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.network;

import cn.harryh.arkpets.utils.Logger;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.URL;
import java.util.*;


/** Chooses the server to download from: a primary source if set, otherwise the fastest backup source that has not
 * failed recently. Strategies are registered by name so that every task uses the same one.
 */
public class SourceStrategy {
    protected static final HashMap<String, SourceStrategy> STRATEGY_POOL = new HashMap<>();

    /** The source always used if set, or {@code null}. */
    protected Source primarySource;
    /** The sources to choose from when there is no primary source. */
    protected final ArrayList<Source> backupSources;

    /** Initializes a strategy with no source. */
    public SourceStrategy() {
        primarySource = null;
        backupSources = new ArrayList<>();
    }

    /** Sets the primary source.
     * @return This strategy.
     */
    public SourceStrategy setPrimarySource(Source source) {
        primarySource = Objects.requireNonNull(source);
        return this;
    }

    /** Sets the primary source.
     * @param name The name of the source, used in the logs.
     * @param url The base URL of the source.
     * @return This strategy.
     */
    public SourceStrategy setPrimarySource(String name, String url) {
        return setPrimarySource(new Source(name, url));
    }

    /** Removes the primary source.
     * @return This strategy.
     */
    public SourceStrategy clearPrimarySource() {
        primarySource = null;
        return this;
    }

    /** Adds a backup source.
     * @return This strategy.
     */
    public SourceStrategy addBackupSource(Source source) {
        backupSources.add(Objects.requireNonNull(source));
        return this;
    }

    /** Adds a backup source.
     * @param name The name of the source, used in the logs.
     * @param url The base URL of the source.
     * @return This strategy.
     */
    public SourceStrategy addBackupSource(String name, String url) {
        return addBackupSource(new Source(name, url));
    }
    
    /** Removes every backup source.
     * @return This strategy.
     */
    public SourceStrategy clearBackupSource() {
        backupSources.clear();
        return this;
    }

    /** Gets the source to use: the primary source if set, otherwise the backup source that failed least recently,
     * then the one with the lowest delay (each source is tested, which may take a moment).
     * @throws IllegalStateException If there is no source.
     */
    public Source getBestSource() {
        if (primarySource != null)
            return primarySource;
        if (backupSources.isEmpty())
            throw new IllegalStateException("No source found in this strategy");
        if (backupSources.size() == 1)
            return backupSources.get(0);
        Logger.info("Network", "Testing real delay");
        // Each test may wait up to its timeout, so the sources are tested at the same time instead of one by one
        backupSources.parallelStream().forEach(Source::testDelay);
        // The least recently failed source first, then the fastest one (the same order as the two stable sorts
        // used before, done in one pass)
        List<Source> sorted = backupSources.stream()
                .sorted(new AvailabilityComparator().thenComparing(new DelayComparator()))
                .toList();
        Source selectedSource = sorted.get(0);
        Logger.info("Network", "Selected the most available " + selectedSource);
        return selectedSource;
    }

    /** Creates and registers an empty strategy.
     * @throws IllegalStateException If the name is already used.
     */
    public static SourceStrategy registerStrategy(String name) {
        if (STRATEGY_POOL.containsKey(name))
            throw new IllegalStateException("Duplicated strategy name: " + name);
        STRATEGY_POOL.put(name, new SourceStrategy());
        return STRATEGY_POOL.get(name);
    }

    /** Gets a registered strategy.
     * @throws IllegalStateException If there is no such strategy.
     */
    public static SourceStrategy getStrategy(String name) {
        if (!STRATEGY_POOL.containsKey(name))
            throw new IllegalStateException("No such strategy name: " + name);
        return STRATEGY_POOL.get(name);
    }


    /** A server to download from. */
    public static class Source {
        /** The name of the source, used in the logs. */
        protected final String tag;
        /** The base URL of the source. */
        protected final String url;
        protected int delay = -1;
        protected long lastErrorNanoTime = -1;

        /** @param tag The name of the source, used in the logs.
         * @param url The base URL of the source.
         */
        public Source(String tag, String url) {
            this.tag = tag;
            this.url = url;
        }

        /** Gets the URL of the source.
         * @throws RuntimeException If the URL is malformed.
         */
        public URL toURL() {
            try {
                return new URL(url);
            } catch (Exception e) {
                throw new RuntimeException("Invalid URL format: " + url, e);
            }
        }

        /** Marks that a download from this source failed, so that the other sources are preferred. */
        public void receiveError() {
            lastErrorNanoTime = System.nanoTime();
            Logger.debug("Network", "Marked source \"" + tag + "\" as an unavailable source");
        }

        /** Measures the time to open a connection to the HTTPS port, waiting at most 1.5 seconds. */
        public void testDelay() {
            testDelay(443, 1500);
        }

        /** Measures the time to open a connection to the source; the delay is -1 if it fails.
         * @param port The port.
         * @param timeoutMillis The longest wait, in milliseconds.
         */
        public void testDelay(int port, int timeoutMillis) {
            Socket socket = new Socket();
            int delayMillis = -1;
            try {
                SocketAddress address = new InetSocketAddress(new URL(url).getHost(), port);
                long start = System.nanoTime();
                socket.connect(address, timeoutMillis);
                long stop = System.nanoTime();
                delayMillis = (int) ((stop - start) / 1_000_000L);
            } catch (IOException ignored) {
            } finally {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            delay = delayMillis;
            Logger.debug("Network", "Real delay for \"" + tag + "\" is " + delay + "ms");
        }

        @Override
        public String toString() {
            return getClass().getSimpleName() + " \"" + tag + "\" (" + delay + "ms)";
        }
    }


    /** Orders the sources from the lowest delay to the highest; the unreachable ones last. */
    public static class DelayComparator implements Comparator<Source> {
        @Override
        public int compare(Source o1, Source o2) {
            if (o1.delay == o2.delay)
                return 0;
            if (o1.delay < 0 && o2.delay >= 0)
                return 1;
            if (o1.delay >= 0 && o2.delay < 0)
                return -1;
            return (o1.delay > o2.delay) ? 1 : -1;
        }
    }


    /** Orders the sources from the one that never failed (or failed longest ago) to the one that failed last. */
    public static class AvailabilityComparator implements Comparator<Source> {
        @Override
        public int compare(Source o1, Source o2) {
            if (o1.lastErrorNanoTime != o2.lastErrorNanoTime)
                return (o1.lastErrorNanoTime > o2.lastErrorNanoTime) ? 1 : -1;
            return 0;
        }
    }
}
