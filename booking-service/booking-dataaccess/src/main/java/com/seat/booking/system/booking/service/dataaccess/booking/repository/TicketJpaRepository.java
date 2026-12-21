package com.seat.booking.system.booking.service.dataaccess.booking.repository;

import com.seat.booking.system.booking.service.dataaccess.booking.entity.TicketEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TicketJpaRepository extends JpaRepository<TicketEntity, UUID> {
    List<TicketEntity> findByBookingIdOrderBySeatCodeAsc(UUID bookingId);
}
