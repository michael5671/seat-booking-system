package com.food.ordering.system.booking.service.messaging.listener.kafka;

import com.food.ordering.system.booking.service.messaging.config.BookingKafkaConfiguration;

import com.food.ordering.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.food.ordering.system.booking.service.domain.valueobject.SeatHoldOutcome;
import com.food.ordering.system.booking.service.domain.ports.input.message.listener.SeatHoldResponseMessageListener;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

@Component
class SeatHoldResponseKafkaListener {
    private final SeatHoldResponseMessageListener listener;

    SeatHoldResponseKafkaListener(SeatHoldResponseMessageListener listener) {
        this.listener = listener;
    }

    @KafkaListener(topics = BookingKafkaConfiguration.RESULTS, groupId = "${ticket.consumer-group}")
    public void receive(SeatHoldMessage message) {
        var outcome = switch (message.getAction()) {
            case HELD -> SeatHoldOutcome.HELD;
            case REJECTED -> SeatHoldOutcome.REJECTED;
            case EXPIRED -> SeatHoldOutcome.EXPIRED;
            case RELEASED -> SeatHoldOutcome.RELEASED;
            default -> null;
        };
        if (outcome != null) {
            var expiresAt = message.getExpiresAt() == null ? null
                    : Instant.ofEpochMilli(message.getExpiresAt()).atOffset(ZoneOffset.UTC);
            listener.applySeatResult(new SeatHoldResponseMessageListener.Result(UUID.fromString(message.getBookingId()),
                    UUID.fromString(message.getPerformanceId()), message.getSeats(), message.getAmountMinor(),
                    message.getCurrency(), outcome, expiresAt, message.getReason()));
        }
    }
}
