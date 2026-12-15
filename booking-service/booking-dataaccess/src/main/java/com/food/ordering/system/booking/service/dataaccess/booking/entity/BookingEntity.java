package com.food.ordering.system.booking.service.dataaccess.booking.entity;

import com.food.ordering.system.booking.service.domain.valueobject.BookingStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "booking")
public class BookingEntity {
    @Id
    private UUID id;
    private UUID customerId;
    private UUID performanceId;
    private String seatCodes;
    private long amountMinor;
    private String currency;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    private OffsetDateTime holdExpiresAt;
    private String reason;

    public void updateState(BookingStatus status, OffsetDateTime expiresAt, String reason) {
        this.status = status;
        this.holdExpiresAt = expiresAt;
        this.reason = reason;
    }
}
