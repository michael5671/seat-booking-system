package com.food.ordering.system.seat.inventory.service.domain.outbox.model;

import com.food.ordering.system.outbox.OutboxStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record SeatHoldResponseOutboxMessage(UUID id, UUID sagaId, OffsetDateTime createdAt, OffsetDateTime processedAt,
                                    String payload, OutboxStatus outboxStatus, Integer version) {
    public SeatHoldResponseOutboxMessage complete(OffsetDateTime time) {
        return new SeatHoldResponseOutboxMessage(id, sagaId, createdAt, time, payload, OutboxStatus.COMPLETED, version);
    }
}
