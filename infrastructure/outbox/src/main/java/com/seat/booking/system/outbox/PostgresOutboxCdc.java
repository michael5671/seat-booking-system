package com.seat.booking.system.outbox;

import org.postgresql.PGConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class PostgresOutboxCdc implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(PostgresOutboxCdc.class);

    private final String url;
    private final Properties properties;
    private final String slot;
    private final Supplier<OutboxDispatchResult> dispatch;
    private Thread worker;

    public PostgresOutboxCdc(String url, String user, String password, String slot, Supplier<OutboxDispatchResult> dispatch) {
        this.url = url;
        this.slot = slot;
        this.dispatch = dispatch;
        properties = new Properties();
        properties.setProperty("user", user);
        properties.setProperty("password", password);
        properties.setProperty("assumeMinServerVersion", "15");
        properties.setProperty("replication", "database");
        properties.setProperty("preferQueryMode", "simple");
        properties.setProperty("connectTimeout", "5");
        properties.setProperty("socketTimeout", "10");
    }

    public void start() {
        worker = Thread.ofVirtual().name("outbox-cdc-" + slot).start(this::listen);
    }

    private void listen() {
        while (!Thread.currentThread().isInterrupted()) {
            try (var connection = DriverManager.getConnection(url, properties);
                 var stream = connection.unwrap(PGConnection.class).getReplicationAPI().replicationStream()
                         .logical().withSlotName(slot).withSlotOption("proto_version", 1)
                         .withSlotOption("publication_names", "ticket_outbox_inserts")
                         .withStatusInterval(1, TimeUnit.SECONDS).start()) {
                LOG.info("Outbox CDC connected to slot {}", slot);
                boolean firstInsert = true;
                boolean pending = true;
                long retryAt = System.nanoTime();
                while (!Thread.currentThread().isInterrupted()) {
                    boolean insert = false;
                    var frame = stream.readPending();
                    for (int count = 0; frame != null && count < 256; count++) {
                        insert |= frame.hasRemaining() && frame.get(frame.position()) == 'I';
                        if (count < 255) {
                            frame = stream.readPending();
                        }
                    }
                    pending |= insert;
                    if (pending && System.nanoTime() - retryAt >= 0) {
                        var result = dispatch.get();
                        boolean failed = result.selected() != result.acknowledged();
                        pending = failed || result.selected() >= 50;
                        if (failed) {
                            retryAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
                        }
                        if (insert && firstInsert) {
                            LOG.info("Outbox CDC dispatched after WAL insert on slot {}", slot);
                            firstInsert = false;
                        }
                    }
                    if (!pending) {
                        var position = stream.getLastReceiveLSN();
                        stream.setAppliedLSN(position);
                        stream.setFlushedLSN(position);
                    }
                    Thread.sleep(25);
                }
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
            } catch (SQLException | RuntimeException failure) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                LOG.warn("Outbox CDC slot {} unavailable; scheduled dispatch can recover pending rows: {}",
                        slot, failure.getMessage());
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    @Override
    public void close() throws InterruptedException {
        if (worker != null) {
            worker.interrupt();
            worker.join(12000);
        }
    }
}
