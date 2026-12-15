package com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity;

import com.food.ordering.system.seat.inventory.service.dataaccess.performance.entity.PerformanceEntity;
import com.food.ordering.system.seat.inventory.service.domain.valueobject.HoldState;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "seat_hold")
public class SeatHoldEntity {
    @Id
    private UUID bookingId;

    private String seatCodes;
    private long amountMinor;
    private OffsetDateTime expiresAt;

    @Enumerated(EnumType.STRING)
    private HoldState state;

    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "performance_id", insertable = false, updatable = false)
    private PerformanceEntity performance;

    public void activate(long amountMinor, OffsetDateTime expiresAt) {
        this.amountMinor = amountMinor;
        this.expiresAt = expiresAt;
        this.state = HoldState.ACTIVE;
    }

    public void updateState(HoldState state, String reason) {
        this.state = state;
        this.reason = reason;
    }
}
