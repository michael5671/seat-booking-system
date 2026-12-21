package com.seat.booking.system.seat.inventory.service.messaging.listener.kafka;

import com.seat.booking.system.seat.inventory.service.messaging.config.SeatInventoryKafkaConfiguration;

import com.seat.booking.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.seat.booking.system.seat.inventory.service.domain.ports.input.message.listener.SeatHoldRequestMessageListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.BatchListenerFailedException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

@Slf4j
@Component
class SeatHoldRequestKafkaListener {
    private final SeatHoldRequestMessageListener listener;
    private final AtomicLong holdCount = new AtomicLong();
    private final LongAdder holdListenerNanos = new LongAdder();
    private final LongAdder holdTransactionNanos = new LongAdder();

    SeatHoldRequestKafkaListener(SeatHoldRequestMessageListener listener) {
        this.listener = listener;
    }

    @KafkaListener(topics = SeatInventoryKafkaConfiguration.COMMANDS, groupId = "${ticket.consumer-group}")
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
        long started = System.nanoTime();
        var action = switch (message.getAction()) {
            case HOLD -> SeatHoldRequestMessageListener.Action.HOLD;
            case RELEASE -> SeatHoldRequestMessageListener.Action.RELEASE;
            case CONFIRM -> SeatHoldRequestMessageListener.Action.CONFIRM;
            default -> throw new IllegalArgumentException("Invalid seat command: " + message.getAction());
        };
        var command = new SeatHoldRequestMessageListener.Command(UUID.fromString(message.getMessageId()),
                UUID.fromString(message.getBookingId()), UUID.fromString(message.getPerformanceId()), action,
                message.getSeats(), message.getAmountMinor(), message.getCurrency());
        long transactionStart = System.nanoTime();
        listener.receive(command);
        long finished = System.nanoTime();

        if (action == SeatHoldRequestMessageListener.Action.HOLD) {
            holdListenerNanos.add(finished - started);
            holdTransactionNanos.add(finished - transactionStart);
            long count = holdCount.incrementAndGet();
            if (count % 100 == 0) {
                log.info("Inventory hold timing count={} listenerMs={} transactionMs={}", count,
                        TimeUnit.NANOSECONDS.toMillis(holdListenerNanos.sum()),
                        TimeUnit.NANOSECONDS.toMillis(holdTransactionNanos.sum()));
            }
        }
    }
}
