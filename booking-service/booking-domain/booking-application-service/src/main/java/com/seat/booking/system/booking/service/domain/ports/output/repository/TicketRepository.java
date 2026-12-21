package com.seat.booking.system.booking.service.domain.ports.output.repository;

import com.seat.booking.system.booking.service.domain.entity.Ticket;

import java.util.List;
import java.util.UUID;

public interface TicketRepository {
    void issue(List<Ticket> tickets);
    List<Ticket> findByBookingId(UUID bookingId);
}
