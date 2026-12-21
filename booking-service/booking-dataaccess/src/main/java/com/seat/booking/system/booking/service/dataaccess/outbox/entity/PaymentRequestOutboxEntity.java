package com.seat.booking.system.booking.service.dataaccess.outbox.entity;

import com.seat.booking.system.outbox.OutboxStatus;
import jakarta.persistence.*;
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
@Table(name = "payment_request_outbox")
public class PaymentRequestOutboxEntity {
    @Id private UUID id;
    private UUID sagaId;
    private OffsetDateTime createdAt;
    private OffsetDateTime processedAt;
    @JdbcTypeCode(SqlTypes.JSON) private String payload;
    @Enumerated(EnumType.STRING) private OutboxStatus outboxStatus;
    @Version private Integer version;
}
