package com.seat.booking.system.booking.service.domain.ports.output.message.publisher;

import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;

import java.util.concurrent.CompletableFuture;

public interface SeatHoldRequestMessagePublisher {
    CompletableFuture<Void> publish(SeatHoldRequestOutboxMessage message);
}
