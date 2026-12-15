package com.food.ordering.system.booking.service.domain.outbox.scheduler;

import com.food.ordering.system.outbox.OutboxScheduler;
import com.food.ordering.system.booking.service.domain.ports.output.message.publisher.SeatHoldRequestMessagePublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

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
