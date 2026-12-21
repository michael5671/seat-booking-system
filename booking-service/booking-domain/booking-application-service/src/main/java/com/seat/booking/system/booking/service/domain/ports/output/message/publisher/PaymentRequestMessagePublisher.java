package com.seat.booking.system.booking.service.domain.ports.output.message.publisher;

import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;

import java.util.concurrent.CompletableFuture;

public interface PaymentRequestMessagePublisher {
    CompletableFuture<Void> publish(PaymentRequestOutboxMessage message);
}
