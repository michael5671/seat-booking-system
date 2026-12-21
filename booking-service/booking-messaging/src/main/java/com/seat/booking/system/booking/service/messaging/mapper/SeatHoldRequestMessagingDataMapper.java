package com.seat.booking.system.booking.service.messaging.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seat.booking.system.kafka.ticket.avro.model.SeatHoldAction;
import com.seat.booking.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestEventPayload;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import org.springframework.stereotype.Component;

@Component
public class SeatHoldRequestMessagingDataMapper {
    private final ObjectMapper objectMapper;

    public SeatHoldRequestMessagingDataMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public SeatHoldMessage outboxMessageToAvroModel(SeatHoldRequestOutboxMessage message) {
        final SeatHoldRequestEventPayload payload;
        try {
            payload = objectMapper.readValue(message.payload(), SeatHoldRequestEventPayload.class);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not read SeatHoldRequestEventPayload JSON", failure);
        }
        return new SeatHoldMessage(payload.messageId().toString(), payload.bookingId().toString(),
                payload.performanceId().toString(), SeatHoldAction.valueOf(payload.action().name()), payload.seats(),
                payload.amountMinor(), payload.currency(), null, null);
    }
}
