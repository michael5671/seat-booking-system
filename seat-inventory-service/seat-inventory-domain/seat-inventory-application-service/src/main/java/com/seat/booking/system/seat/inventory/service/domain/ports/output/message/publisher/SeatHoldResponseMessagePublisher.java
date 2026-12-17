package com.seat.booking.system.seat.inventory.service.domain.ports.output.message.publisher;

import com.seat.booking.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;

import java.util.concurrent.CompletableFuture;

public interface SeatHoldResponseMessagePublisher {
    CompletableFuture<Void> publish(SeatHoldResponseOutboxMessage message);
}
