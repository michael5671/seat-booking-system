package com.seat.booking.system.booking.service.domain.outbox.model;

import java.util.UUID;

public record PaymentRequestEventPayload(UUID messageId, UUID bookingId, UUID customerId,
                                         long amountMinor, String currency, Action action, long createdAtMillis) {
    public enum Action { PENDING, CANCELLED }
}
