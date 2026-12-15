package com.food.ordering.system.seat.inventory.service.dataaccess.outbox.mapper;

import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;
import com.food.ordering.system.seat.inventory.service.dataaccess.outbox.entity.SeatHoldResponseOutboxEntity;
import org.springframework.stereotype.Component;

@Component
public class SeatHoldResponseOutboxDataAccessMapper {
    public SeatHoldResponseOutboxEntity outboxMessageToOutboxEntity(SeatHoldResponseOutboxMessage message) {
        return new SeatHoldResponseOutboxEntity(message.id(), message.sagaId(), message.createdAt(), message.processedAt(),
                message.payload(), message.outboxStatus(), message.version());
    }

    public SeatHoldResponseOutboxMessage outboxEntityToOutboxMessage(SeatHoldResponseOutboxEntity entity) {
        return new SeatHoldResponseOutboxMessage(entity.getId(), entity.getSagaId(), entity.getCreatedAt(),
                entity.getProcessedAt(), entity.getPayload(), entity.getOutboxStatus(), entity.getVersion());
    }
}
