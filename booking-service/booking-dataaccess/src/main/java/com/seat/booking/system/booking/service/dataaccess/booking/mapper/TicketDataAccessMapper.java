package com.seat.booking.system.booking.service.dataaccess.booking.mapper;

import com.seat.booking.system.booking.service.dataaccess.booking.entity.TicketEntity;
import com.seat.booking.system.booking.service.domain.entity.Ticket;
import org.springframework.stereotype.Component;

@Component
public class TicketDataAccessMapper {
    public TicketEntity toEntity(Ticket ticket) {
        return new TicketEntity(ticket.id(), ticket.bookingId(), ticket.performanceId(), ticket.seatCode(), ticket.issuedAt());
    }

    public Ticket toDomain(TicketEntity entity) {
        return new Ticket(entity.getId(), entity.getBookingId(), entity.getPerformanceId(),
                entity.getSeatCode(), entity.getIssuedAt());
    }
}
