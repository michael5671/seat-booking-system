package com.food.ordering.system.booking.service.domain.valueobject;

public enum BookingStatus {
    PENDING_HOLD, PENDING_PAYMENT, HOLD_REJECTED, HOLD_EXPIRED;

    public BookingStatus after(SeatHoldOutcome action) {
        return switch (action) {
            case HELD -> this == PENDING_HOLD ? PENDING_PAYMENT : this;
            case REJECTED -> this == PENDING_HOLD ? HOLD_REJECTED : this;
            case EXPIRED, RELEASED -> this == PENDING_HOLD || this == PENDING_PAYMENT ? HOLD_EXPIRED : this;
        };
    }
}
