package com.food.ordering.system.seat.inventory.service.messaging.listener.kafka;

import com.food.ordering.system.seat.inventory.service.messaging.config.SeatInventoryKafkaConfiguration;

import com.food.ordering.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.food.ordering.system.seat.inventory.service.domain.ports.input.message.listener.SeatHoldRequestMessageListener;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
class SeatHoldRequestKafkaListener {
    private final SeatHoldRequestMessageListener listener;

    SeatHoldRequestKafkaListener(SeatHoldRequestMessageListener listener) {
        this.listener = listener;
    }

    @KafkaListener(topics = SeatInventoryKafkaConfiguration.COMMANDS, groupId = "${ticket.consumer-group}")
    public void receive(SeatHoldMessage message) {
        var action = switch (message.getAction()) {
            case HOLD -> SeatHoldRequestMessageListener.Action.HOLD;
            case RELEASE -> SeatHoldRequestMessageListener.Action.RELEASE;
            case CONFIRM -> SeatHoldRequestMessageListener.Action.CONFIRM;
            default -> throw new IllegalArgumentException("Invalid seat command: " + message.getAction());
        };
        listener.receive(new SeatHoldRequestMessageListener.Command(UUID.fromString(message.getMessageId()),
                UUID.fromString(message.getBookingId()), UUID.fromString(message.getPerformanceId()), action,
                message.getSeats(), message.getAmountMinor(), message.getCurrency()));
    }
}
