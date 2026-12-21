package com.seat.booking.system.booking.service.domain.outbox.scheduler;

import com.seat.booking.system.outbox.OutboxScheduler;
import com.seat.booking.system.outbox.OutboxDispatchResult;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.ports.output.message.publisher.SeatHoldRequestMessagePublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class SeatHoldRequestOutboxScheduler implements OutboxScheduler {
    private final SeatHoldRequestOutboxHelper helper;
    private final SeatHoldRequestMessagePublisher publisher;

    public SeatHoldRequestOutboxScheduler(SeatHoldRequestOutboxHelper helper, SeatHoldRequestMessagePublisher publisher) {
        this.helper = helper;
        this.publisher = publisher;
    }

    @Override
    @Transactional
    public void processOutboxMessage() {
        dispatchBatch();
    }

    @Transactional
    public OutboxDispatchResult dispatchBatch() {
        long start = System.nanoTime();
        var messages = helper.getStartedOutboxMessages();
        long readNanos = System.nanoTime() - start;
        if (log.isDebugEnabled()) {
            long pickedAt = System.currentTimeMillis();
            for (var message : messages) {
                log.debug("Booking outbox wait bookingId={} waitMs={}", message.sagaId(),
                        pickedAt - message.createdAt().toInstant().toEpochMilli());
            }
        }
        long publishStart = System.nanoTime();
        var pending = new LinkedHashMap<SeatHoldRequestOutboxMessage, CompletableFuture<Void>>();
        for (var message : messages) {
            try {
                pending.put(message, publisher.publish(message).orTimeout(10, TimeUnit.SECONDS));
            } catch (RuntimeException failure) {
                log.warn("Could not publish seat hold outbox message {}", message.id(), failure);
            }
        }

        var acknowledged = new ArrayList<SeatHoldRequestOutboxMessage>();
        pending.forEach((message, result) -> {
            try {
                result.join();
                acknowledged.add(message);
            } catch (RuntimeException failure) {
                log.warn("Could not publish seat hold outbox message {}", message.id(), failure);
            }
        });
        long publishNanos = System.nanoTime() - publishStart;

        long updateStart = System.nanoTime();
        acknowledged.forEach(helper::completeOutboxMessage);
        long updateNanos = System.nanoTime() - updateStart;
        logBatchTiming(start, messages.size(), acknowledged.size(), readNanos, publishNanos, updateNanos);
        return new OutboxDispatchResult(messages.size(), acknowledged.size());
    }

    private void logBatchTiming(long start, int count, int completed, long readNanos, long publishNanos,
                                long updateNanos) {
        if (count > 0) {
            long bodyNanos = System.nanoTime() - start;
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    log.info("Booking outbox batch rows={} completed={} readMs={} publishMs={} updateMs={} commitMs={}",
                            count, completed, TimeUnit.NANOSECONDS.toMillis(readNanos),
                            TimeUnit.NANOSECONDS.toMillis(publishNanos), TimeUnit.NANOSECONDS.toMillis(updateNanos),
                            TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start - bodyNanos));
                }
            });
        }
    }
}
