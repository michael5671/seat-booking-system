package com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity;

import com.food.ordering.system.seat.inventory.service.domain.valueobject.SeatState;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "performance_seat")
public class PerformanceSeatEntity {
    @EmbeddedId
    private PerformanceSeatEntityId id;

    @Column(updatable = false)
    private long priceMinor;

    @Enumerated(EnumType.STRING)
    private SeatState state;

    private UUID bookingId;

    public void holdFor(UUID bookingId) {
        this.state = SeatState.HELD;
        this.bookingId = bookingId;
    }

    public void updateAllocation(SeatState state) {
        this.state = state;
        if (state == SeatState.AVAILABLE) {
            this.bookingId = null;
        }
    }
}
