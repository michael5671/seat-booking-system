package com.seat.booking.system.payment.service.domain.ports.output.message.publisher;

import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.domain.outbox.model.OrderOutboxMessage;

import java.util.function.BiConsumer;

public interface PaymentResponseMessagePublisher {
    void publish(OrderOutboxMessage orderOutboxMessage,
                 BiConsumer<OrderOutboxMessage, OutboxStatus> outboxCallback);
}
