package com.food.ordering.system.seat.inventory.service.dataaccess.performance.entity;

import com.food.ordering.system.seat.inventory.service.domain.valueobject.SeatState;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Immutable
@Subselect("""
        SELECT c.performance_id::text || ':' || COALESCE(c.seat_code, '') AS id,
               c.performance_id, c.event_id, c.event_title, c.starts_at, c.currency,
               c.seat_code, c.seat_price_minor, s.state
        FROM performance_catalog_m_view c
        LEFT JOIN performance_seat s ON s.performance_id = c.performance_id AND s.code = c.seat_code
        """)
public class PerformanceCatalogViewEntity {
    @Id
    private String id;
    private UUID performanceId;
    private UUID eventId;
    private String eventTitle;
    private OffsetDateTime startsAt;
    private String currency;
    private String seatCode;
    private Long seatPriceMinor;

    @Enumerated(EnumType.STRING)
    private SeatState state;
}
