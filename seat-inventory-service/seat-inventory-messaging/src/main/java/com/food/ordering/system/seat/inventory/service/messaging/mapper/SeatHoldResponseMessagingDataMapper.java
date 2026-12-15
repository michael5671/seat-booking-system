package com.food.ordering.system.seat.inventory.service.messaging.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.food.ordering.system.kafka.ticket.avro.model.SeatHoldAction;
import com.food.ordering.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseEventPayload;
import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;
import org.springframework.stereotype.Component;

@Component
public class SeatHoldResponseMessagingDataMapper {
    private final ObjectMapper objectMapper;

    public SeatHoldResponseMessagingDataMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public SeatHoldMessage outboxMessageToAvroModel(SeatHoldResponseOutboxMessage message) {
        final SeatHoldResponseEventPayload payload;
        try {
            payload = objectMapper.readValue(message.payload(), SeatHoldResponseEventPayload.class);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not read SeatHoldResponseEventPayload JSON", failure);
        }
        return new SeatHoldMessage(payload.messageId().toString(), payload.bookingId().toString(),
                payload.performanceId().toString(), SeatHoldAction.valueOf(payload.outcome().name()), payload.seats(),
                payload.amount(), payload.currency(), payload.expiresAtEpochMillis(), payload.reason());
    }
}
