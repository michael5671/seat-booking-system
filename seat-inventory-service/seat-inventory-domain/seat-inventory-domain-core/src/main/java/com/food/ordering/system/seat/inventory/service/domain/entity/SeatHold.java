package com.food.ordering.system.seat.inventory.service.domain.entity;

import com.food.ordering.system.seat.inventory.service.domain.valueobject.HoldState;
import com.food.ordering.system.seat.inventory.service.domain.valueobject.SeatState;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SeatHold(UUID bookingId, UUID performanceId, List<String> seats, long amount,
                       OffsetDateTime expiresAt, HoldState state, String currency) {
    public SeatHold {
        seats = List.copyOf(seats);
    }

    public boolean belongsTo(UUID performance, List<String> requestedSeats) {
        return performanceId.equals(performance) && seats.equals(requestedSeats);
    }

    public HoldState confirmAt(OffsetDateTime now) {
        return state == HoldState.ACTIVE
                ? (expiresAt.isAfter(now) ? HoldState.CONFIRMED : HoldState.EXPIRED)
                : state;
    }

    public HoldState releaseAt(OffsetDateTime now) {
        return state == HoldState.ACTIVE
                ? (expiresAt.isAfter(now) ? HoldState.RELEASED : HoldState.EXPIRED)
                : state;
    }

    public static Quote evaluate(List<String> requestedSeats, List<PerformanceSeat> lockedSeats, long acceptedAmount,
                                 String acceptedCurrency, String performanceCurrency) {
        if (lockedSeats.size() != requestedSeats.size()
                || lockedSeats.stream().anyMatch(seat -> seat.state() != SeatState.AVAILABLE)) {
            return new Quote(0, "SEAT_UNAVAILABLE");
        }
        long total = lockedSeats.stream().map(PerformanceSeat::priceMinor).reduce(0L, Math::addExact);
        return new Quote(total, total == acceptedAmount && performanceCurrency.equals(acceptedCurrency)
                ? null : "QUOTE_CHANGED");
    }

    public record Quote(long amount, String rejectionReason) {
        public boolean accepted() {
            return rejectionReason == null;
        }
    }
}
