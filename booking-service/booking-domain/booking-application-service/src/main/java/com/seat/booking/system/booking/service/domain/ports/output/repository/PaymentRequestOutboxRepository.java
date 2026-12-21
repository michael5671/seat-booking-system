package com.seat.booking.system.booking.service.domain.ports.output.repository;

import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import com.seat.booking.system.outbox.OutboxStatus;

import java.util.List;

public interface PaymentRequestOutboxRepository {
    void save(PaymentRequestOutboxMessage message);
    List<PaymentRequestOutboxMessage> findBatchByOutboxStatus(OutboxStatus status);
    int deleteByOutboxStatus(OutboxStatus status);
}
