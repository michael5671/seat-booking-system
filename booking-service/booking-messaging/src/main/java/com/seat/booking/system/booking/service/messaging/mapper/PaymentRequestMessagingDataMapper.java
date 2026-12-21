package com.seat.booking.system.booking.service.messaging.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestEventPayload;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import com.seat.booking.system.kafka.ticket.avro.model.PaymentRequestAvroModel;
import com.seat.booking.system.kafka.ticket.avro.model.PaymentRequestStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

@Component
public class PaymentRequestMessagingDataMapper {
    private final ObjectMapper objectMapper;

    public PaymentRequestMessagingDataMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public PaymentRequestAvroModel outboxMessageToAvroModel(PaymentRequestOutboxMessage message) {
        final PaymentRequestEventPayload payload;
        try {
            payload = objectMapper.readValue(message.payload(), PaymentRequestEventPayload.class);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not read PaymentRequestEventPayload JSON", failure);
        }
        if (!"USD".equals(payload.currency())) {
            throw new IllegalArgumentException("Credit payments support USD only");
        }
        return PaymentRequestAvroModel.newBuilder()
                .setId(payload.messageId().toString())
                .setSagaId(payload.bookingId().toString())
                .setBookingId(payload.bookingId().toString())
                .setCustomerId(payload.customerId().toString())
                .setPrice(BigDecimal.valueOf(payload.amountMinor(), 2))
                .setCreatedAt(Instant.ofEpochMilli(payload.createdAtMillis()))
                .setPaymentRequestStatus(PaymentRequestStatus.valueOf(payload.action().name()))
                .build();
    }
}
