package com.food.ordering.system.seat.inventory.service.domain.outbox.model;

import java.util.List;
import java.util.UUID;

public record SeatHoldResponseEventPayload(UUID messageId, UUID bookingId, UUID performanceId, Outcome outcome,
                         List<String> seats, long amount, String currency, Long expiresAtEpochMillis, String reason) {
    public enum Outcome { HELD, REJECTED, EXPIRED, RELEASED, CONFIRMED, CONFIRMATION_REJECTED }
}
