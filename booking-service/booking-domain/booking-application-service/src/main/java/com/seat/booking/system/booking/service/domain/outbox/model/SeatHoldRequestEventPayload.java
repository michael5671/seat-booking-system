package com.seat.booking.system.booking.service.domain.outbox.model;

import java.util.List;
import java.util.UUID;

public record SeatHoldRequestEventPayload(UUID messageId, UUID bookingId, UUID performanceId, List<String> seats,
                          long amountMinor, String currency, Action action) {
    public enum Action { HOLD, CONFIRM, RELEASE }

    public SeatHoldRequestEventPayload(UUID messageId, UUID bookingId, UUID performanceId, List<String> seats,
                                       long amountMinor, String currency) {
        this(messageId, bookingId, performanceId, seats, amountMinor, currency, Action.HOLD);
    }
}
