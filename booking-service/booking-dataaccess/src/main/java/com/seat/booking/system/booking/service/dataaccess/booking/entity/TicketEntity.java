package com.seat.booking.system.booking.service.dataaccess.booking.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "booking_ticket")
public class TicketEntity {
    @Id private UUID id;
    private UUID bookingId;
    private UUID performanceId;
    private String seatCode;
    private OffsetDateTime issuedAt;
}
