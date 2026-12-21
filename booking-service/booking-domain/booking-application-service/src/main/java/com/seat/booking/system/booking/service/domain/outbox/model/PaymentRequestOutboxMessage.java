package com.seat.booking.system.booking.service.domain.outbox.model;

import com.seat.booking.system.outbox.OutboxStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PaymentRequestOutboxMessage(UUID id, UUID sagaId, OffsetDateTime createdAt,
                                          OffsetDateTime processedAt, String payload,
                                          OutboxStatus outboxStatus, Integer version) {
    public PaymentRequestOutboxMessage complete(OffsetDateTime time) {
        return new PaymentRequestOutboxMessage(id, sagaId, createdAt, time, payload, OutboxStatus.COMPLETED, version);
    }
}
