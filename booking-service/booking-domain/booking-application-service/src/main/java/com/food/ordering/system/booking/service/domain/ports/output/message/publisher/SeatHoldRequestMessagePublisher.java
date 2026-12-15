package com.food.ordering.system.booking.service.domain.ports.output.message.publisher;

import com.food.ordering.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;

import java.util.concurrent.CompletableFuture;

public interface SeatHoldRequestMessagePublisher {
    CompletableFuture<Void> publish(SeatHoldRequestOutboxMessage message);
}
