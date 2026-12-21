package com.seat.booking.system.booking.service.messaging.listener.kafka;

import com.seat.booking.system.booking.service.messaging.config.BookingKafkaConfiguration;

import com.seat.booking.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.seat.booking.system.booking.service.domain.valueobject.SeatHoldOutcome;
import com.seat.booking.system.booking.service.domain.ports.input.message.listener.SeatHoldResponseMessageListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.BatchListenerFailedException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
class SeatHoldResponseKafkaListener {
    private final SeatHoldResponseMessageListener listener;

    SeatHoldResponseKafkaListener(SeatHoldResponseMessageListener listener) {
        this.listener = listener;
    }

    @KafkaListener(topics = BookingKafkaConfiguration.RESULTS, groupId = "${ticket.consumer-group}")
    public void receive(List<SeatHoldMessage> messages) {
        for (int index = 0; index < messages.size(); index++) {
            try {
                process(messages.get(index));
            } catch (RuntimeException failure) {
                throw new BatchListenerFailedException("Could not process seat hold message", failure, index);
            }
        }
    }

    private void process(SeatHoldMessage message) {
        var outcome = switch (message.getAction()) {
            case HELD -> SeatHoldOutcome.HELD;
            case REJECTED -> SeatHoldOutcome.REJECTED;
            case EXPIRED -> SeatHoldOutcome.EXPIRED;
            case RELEASED -> SeatHoldOutcome.RELEASED;
            case CONFIRMED -> SeatHoldOutcome.CONFIRMED;
            case CONFIRMATION_REJECTED -> SeatHoldOutcome.CONFIRMATION_REJECTED;
            default -> null;
        };
        if (outcome != null) {
            var expiresAt = message.getExpiresAt() == null ? null
                    : Instant.ofEpochMilli(message.getExpiresAt()).atOffset(ZoneOffset.UTC);
            var result = new SeatHoldResponseMessageListener.Result(UUID.fromString(message.getBookingId()),
                    UUID.fromString(message.getPerformanceId()), message.getSeats(), message.getAmountMinor(),
                    message.getCurrency(), outcome, expiresAt, message.getReason());
            long started = System.nanoTime();
            listener.applySeatResult(result);
            log.debug("Booking result transaction bookingId={} elapsedMicros={} outcome={}",
                    message.getBookingId(), TimeUnit.NANOSECONDS.toMicros(System.nanoTime() - started), outcome);
        }
    }
}
