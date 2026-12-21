package com.seat.booking.system.seat.inventory.service.domain.outbox.scheduler;

import com.seat.booking.system.outbox.OutboxScheduler;
import com.seat.booking.system.outbox.OutboxDispatchResult;
import com.seat.booking.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;
import com.seat.booking.system.seat.inventory.service.domain.ports.output.message.publisher.SeatHoldResponseMessagePublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class SeatHoldResponseOutboxScheduler implements OutboxScheduler {
    private final SeatHoldResponseOutboxHelper helper;
    private final SeatHoldResponseMessagePublisher publisher;

    public SeatHoldResponseOutboxScheduler(SeatHoldResponseOutboxHelper helper, SeatHoldResponseMessagePublisher publisher) {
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
        var pending = new LinkedHashMap<SeatHoldResponseOutboxMessage, CompletableFuture<Void>>();
        var messages = helper.getStartedOutboxMessages();
        for (var message : messages) {
            try {
                pending.put(message, publisher.publish(message).orTimeout(10, TimeUnit.SECONDS));
            } catch (RuntimeException failure) {
                log.warn("Could not publish seat hold outbox message {}", message.id(), failure);
            }
        }

        int completed = 0;
        for (var entry : pending.entrySet()) {
            var message = entry.getKey();
            try {
                entry.getValue().join();
            } catch (RuntimeException failure) {
                log.warn("Could not publish seat hold outbox message {}", message.id(), failure);
                continue;
            }
            helper.completeOutboxMessage(message);
            completed++;
        }
        return new OutboxDispatchResult(messages.size(), completed);
    }
}
