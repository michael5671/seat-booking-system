package com.seat.booking.system.booking.service.domain.valueobject;

import com.seat.booking.system.domain.valueobject.PaymentStatus;

public enum BookingStatus {
    PENDING_HOLD, PENDING_PAYMENT, HOLD_REJECTED, HOLD_EXPIRED,
    CONFIRMING_SEATS, CONFIRMED, RELEASING_SEATS, PAYMENT_FAILED,
    REFUND_PENDING, REFUNDED, REFUND_FAILED;

    public BookingStatus after(SeatHoldOutcome action) {
        return switch (action) {
            case HELD -> this == PENDING_HOLD ? PENDING_PAYMENT : this;
            case REJECTED -> this == PENDING_HOLD ? HOLD_REJECTED : this;
            case EXPIRED, RELEASED -> switch (this) {
                case PENDING_HOLD, PENDING_PAYMENT -> HOLD_EXPIRED;
                case RELEASING_SEATS -> PAYMENT_FAILED;
                case CONFIRMING_SEATS -> REFUND_PENDING;
                default -> this;
            };
            case CONFIRMED -> this == CONFIRMING_SEATS ? CONFIRMED : this;
            case CONFIRMATION_REJECTED -> this == CONFIRMING_SEATS ? REFUND_PENDING : this;
        };
    }

    public BookingStatus after(PaymentStatus result) {
        return switch (result) {
            case COMPLETED -> switch (this) {
                case PENDING_PAYMENT -> CONFIRMING_SEATS;
                case HOLD_EXPIRED -> REFUND_PENDING;
                default -> this;
            };
            case FAILED -> switch (this) {
                case PENDING_PAYMENT -> RELEASING_SEATS;
                case REFUND_PENDING -> REFUND_FAILED;
                default -> this;
            };
            case CANCELLED -> this == REFUND_PENDING ? REFUNDED : this;
        };
    }
}
