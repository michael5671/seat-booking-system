package com.seat.booking.system.booking.service.dataaccess.outbox.mapper;

import com.seat.booking.system.booking.service.dataaccess.outbox.entity.PaymentRequestOutboxEntity;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import org.springframework.stereotype.Component;

@Component
public class PaymentRequestOutboxDataAccessMapper {
    public PaymentRequestOutboxEntity toEntity(PaymentRequestOutboxMessage message) {
        return new PaymentRequestOutboxEntity(message.id(), message.sagaId(), message.createdAt(),
                message.processedAt(), message.payload(), message.outboxStatus(), message.version());
    }

    public PaymentRequestOutboxMessage toMessage(PaymentRequestOutboxEntity entity) {
        return new PaymentRequestOutboxMessage(entity.getId(), entity.getSagaId(), entity.getCreatedAt(),
                entity.getProcessedAt(), entity.getPayload(), entity.getOutboxStatus(), entity.getVersion());
    }
}
