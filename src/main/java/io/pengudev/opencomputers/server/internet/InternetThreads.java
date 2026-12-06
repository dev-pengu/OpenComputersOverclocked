package io.pengudev.opencomputers.server.internet;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.InternetConfig;

import java.io.IOException;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The background threads of internet cards: a pool for host name lookups and HTTP requests, and a thread waiting
 * for TCP sockets to have data, to tell their computers.
 */
public final class InternetThreads {

    private InternetThreads() {}

    private static final class Pool {

        static final ExecutorService INSTANCE = create();

        private static ExecutorService create() {
            AtomicInteger count = new AtomicInteger();
            return Executors.newFixedThreadPool(ConfigModules.get(InternetConfig.class).threads, runnable -> {
                Thread thread = new Thread(runnable, "OpenComputers-Internet-" + count.incrementAndGet());
                thread.setDaemon(true);
                return thread;
            });
        }
    }

    public static ExecutorService pool() {
        return Pool.INSTANCE;
    }

    // ----------------------------------------------------------------------- //

    private static final class Notifier {

        static final Queue<Registration> PENDING = new ConcurrentLinkedQueue<>();
        static final Selector SELECTOR = open();

        private record Registration(SocketChannel channel, Runnable onReadable) {}

        private static Selector open() {
            try {
                Selector selector = Selector.open();
                Thread thread = new Thread(() -> run(selector), "OpenComputers-Internet-TCP");
                thread.setDaemon(true);
                thread.start();
                return selector;
            } catch (IOException e) {
                throw new IllegalStateException("Failed opening a selector for TCP connections.", e);
            }
        }

        private static void run(Selector selector) {
            while (true) {
                try {
                    Registration registration;
                    while ((registration = PENDING.poll()) != null) {
                        try {
                            registration.channel().register(selector, SelectionKey.OP_READ,
                                    registration.onReadable());
                        } catch (ClosedChannelException ignored) {
                            // Closed while waiting.
                        }
                    }
                    selector.select();
                    for (SelectionKey key : selector.selectedKeys()) {
                        if (key.isValid() && key.isReadable()) {
                            ((Runnable) key.attachment()).run();
                        }
                        key.cancel();
                    }
                    selector.selectedKeys().clear();
                    selector.selectNow();
                } catch (IOException | RuntimeException e) {
                    OpenComputers.log().error("Error in the TCP selector loop.", e);
                }
            }
        }
    }

    public static void notifyWhenReadable(SocketChannel channel, Runnable onReadable) {
        Notifier.PENDING.add(new Notifier.Registration(channel, onReadable));
        Notifier.SELECTOR.wakeup();
    }
}
