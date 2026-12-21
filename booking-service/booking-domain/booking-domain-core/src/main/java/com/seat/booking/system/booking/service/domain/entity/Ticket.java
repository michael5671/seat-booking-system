package com.seat.booking.system.booking.service.domain.entity;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

public record Ticket(UUID id, UUID bookingId, UUID performanceId, String seatCode, OffsetDateTime issuedAt) {
    public static List<Ticket> issueFor(Booking booking) {
        if (booking.status() != com.seat.booking.system.booking.service.domain.valueobject.BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Tickets require a confirmed booking");
        }
        var issuedAt = OffsetDateTime.now(ZoneOffset.UTC);
        return booking.seats().stream()
                .map(seat -> new Ticket(UUID.randomUUID(), booking.id(), booking.performanceId(), seat, issuedAt))
                .toList();
    }
}
