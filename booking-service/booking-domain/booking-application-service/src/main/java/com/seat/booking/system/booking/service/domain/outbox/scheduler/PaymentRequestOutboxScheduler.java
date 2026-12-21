package com.seat.booking.system.booking.service.domain.outbox.scheduler;

import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.ports.output.message.publisher.PaymentRequestMessagePublisher;
import com.seat.booking.system.outbox.OutboxDispatchResult;
import com.seat.booking.system.outbox.OutboxScheduler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class PaymentRequestOutboxScheduler implements OutboxScheduler {
    private final PaymentRequestOutboxHelper helper;
    private final PaymentRequestMessagePublisher publisher;

    public PaymentRequestOutboxScheduler(PaymentRequestOutboxHelper helper, PaymentRequestMessagePublisher publisher) {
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
        var messages = helper.getStartedOutboxMessages();
        var pending = new LinkedHashMap<PaymentRequestOutboxMessage, CompletableFuture<Void>>();
        for (var message : messages) {
            try {
                pending.put(message, publisher.publish(message).orTimeout(10, TimeUnit.SECONDS));
            } catch (RuntimeException failure) {
                log.warn("Could not publish payment outbox message {}", message.id(), failure);
            }
        }
        int acknowledged = 0;
        for (var entry : pending.entrySet()) {
            try {
                entry.getValue().join();
                helper.completeOutboxMessage(entry.getKey());
                acknowledged++;
            } catch (RuntimeException failure) {
                log.warn("Could not publish payment outbox message {}", entry.getKey().id(), failure);
            }
        }
        return new OutboxDispatchResult(messages.size(), acknowledged);
    }
}
