package com.food.ordering.system.booking.service.dataaccess.outbox.mapper;

import com.food.ordering.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import com.food.ordering.system.booking.service.dataaccess.outbox.entity.SeatHoldRequestOutboxEntity;
import org.springframework.stereotype.Component;

@Component
public class SeatHoldRequestOutboxDataAccessMapper {
    public SeatHoldRequestOutboxEntity outboxMessageToOutboxEntity(SeatHoldRequestOutboxMessage message) {
        return new SeatHoldRequestOutboxEntity(message.id(), message.sagaId(), message.createdAt(), message.processedAt(),
                message.payload(), message.outboxStatus(), message.version());
    }

    public SeatHoldRequestOutboxMessage outboxEntityToOutboxMessage(SeatHoldRequestOutboxEntity entity) {
        return new SeatHoldRequestOutboxMessage(entity.getId(), entity.getSagaId(), entity.getCreatedAt(),
                entity.getProcessedAt(), entity.getPayload(), entity.getOutboxStatus(), entity.getVersion());
    }
}
