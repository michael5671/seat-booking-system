package com.food.ordering.system.seat.inventory.service.dataaccess.outbox.entity;

import com.food.ordering.system.outbox.OutboxStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "seat_hold_response_outbox")
public class SeatHoldResponseOutboxEntity {
    @Id
    private UUID id;
    private UUID sagaId;
    private OffsetDateTime createdAt;
    private OffsetDateTime processedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;

    @Enumerated(EnumType.STRING)
    private OutboxStatus outboxStatus;

    @Version
    private Integer version;
}
