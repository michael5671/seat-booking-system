package com.seat.booking.system.seat.inventory.service.domain.dto;

import com.seat.booking.system.seat.inventory.service.domain.valueobject.SeatState;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PerformanceView(UUID id, UUID eventId, String eventTitle, OffsetDateTime startsAt,
                              String currency, List<SeatView> seats) {
    public PerformanceView {
        seats = List.copyOf(seats);
    }

    public record SeatView(String code, long priceMinor, SeatState state) {}
}
