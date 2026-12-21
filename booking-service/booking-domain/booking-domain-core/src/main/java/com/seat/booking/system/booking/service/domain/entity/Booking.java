package com.seat.booking.system.booking.service.domain.entity;

import com.seat.booking.system.booking.service.domain.valueobject.BookingStatus;
import com.seat.booking.system.booking.service.domain.valueobject.SeatHoldOutcome;
import com.seat.booking.system.domain.valueobject.PaymentStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record Booking(UUID id, UUID customerId, UUID performanceId, List<String> seats, long amountMinor,
                      String currency, BookingStatus status, OffsetDateTime holdExpiresAt, String reason) {
    public Booking {
        seats = List.copyOf(seats);
    }

    public static Booking pending(UUID id, UUID customerId, UUID performanceId, List<String> seats,
                                  long amountMinor, String currency) {
        return new Booking(id, customerId, performanceId, seats, amountMinor, currency,
                BookingStatus.PENDING_HOLD, null, null);
    }

    public Booking apply(SeatHoldOutcome outcome, OffsetDateTime expiry, String reason) {
        var next = status.after(outcome);
        if (next == status) {
            return this;
        }
        return new Booking(id, customerId, performanceId, seats, amountMinor, currency,
                next, expiry == null ? holdExpiresAt : expiry, reason == null ? this.reason : reason);
    }

    public Booking apply(PaymentStatus result, String reason) {
        var next = status.after(result);
        return next == status ? this : new Booking(id, customerId, performanceId, seats, amountMinor, currency,
                next, holdExpiresAt, reason == null || reason.isBlank() ? this.reason : reason);
    }

    public boolean matches(UUID customer, UUID performance, List<String> requestedSeats, long amount,
                           String requestedCurrency) {
        return customerId.equals(customer) && performanceId.equals(performance) && seats.equals(requestedSeats)
                && amountMinor == amount && currency.equals(requestedCurrency);
    }
}
