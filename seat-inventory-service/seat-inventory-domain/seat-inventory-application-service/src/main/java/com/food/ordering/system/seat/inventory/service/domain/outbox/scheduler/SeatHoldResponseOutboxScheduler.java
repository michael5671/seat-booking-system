package com.food.ordering.system.seat.inventory.service.domain.outbox.scheduler;

import com.food.ordering.system.outbox.OutboxScheduler;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.message.publisher.SeatHoldResponseMessagePublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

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
    @Scheduled(fixedDelayString = "${ticket.outbox.poll-ms:1000}",
            initialDelayString = "${ticket.outbox.initial-delay-ms:1000}")
    public void processOutboxMessage() {
        var pending = helper.getStartedOutboxMessage();
        if (pending.isPresent()) {
            var message = pending.get();
            publisher.publish(message).orTimeout(10, TimeUnit.SECONDS).join();
            helper.completeOutboxMessage(message);
        }
    }
}
