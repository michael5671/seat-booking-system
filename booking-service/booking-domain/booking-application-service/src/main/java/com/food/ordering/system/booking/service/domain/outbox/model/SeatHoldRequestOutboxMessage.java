package com.food.ordering.system.booking.service.domain.outbox.model;

import com.food.ordering.system.outbox.OutboxStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record SeatHoldRequestOutboxMessage(UUID id, UUID sagaId, OffsetDateTime createdAt, OffsetDateTime processedAt,
                                    String payload, OutboxStatus outboxStatus, Integer version) {
    public SeatHoldRequestOutboxMessage complete(OffsetDateTime time) {
        return new SeatHoldRequestOutboxMessage(id, sagaId, createdAt, time, payload, OutboxStatus.COMPLETED, version);
    }
}
