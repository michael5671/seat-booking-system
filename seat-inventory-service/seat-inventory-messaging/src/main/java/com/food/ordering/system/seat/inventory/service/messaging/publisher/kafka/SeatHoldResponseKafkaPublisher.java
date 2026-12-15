package com.food.ordering.system.seat.inventory.service.messaging.publisher.kafka;

import com.food.ordering.system.kafka.producer.service.KafkaProducer;
import com.food.ordering.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.message.publisher.SeatHoldResponseMessagePublisher;
import com.food.ordering.system.seat.inventory.service.messaging.config.SeatInventoryKafkaConfiguration;
import com.food.ordering.system.seat.inventory.service.messaging.mapper.SeatHoldResponseMessagingDataMapper;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
class SeatHoldResponseKafkaPublisher implements SeatHoldResponseMessagePublisher {
    private final KafkaProducer<String, SeatHoldMessage> producer;
    private final SeatHoldResponseMessagingDataMapper mapper;

    SeatHoldResponseKafkaPublisher(KafkaProducer<String, SeatHoldMessage> producer, SeatHoldResponseMessagingDataMapper mapper) {
        this.producer = producer;
        this.mapper = mapper;
    }

    @Override
    public CompletableFuture<Void> publish(SeatHoldResponseOutboxMessage message) {
        SeatHoldMessage model = mapper.outboxMessageToAvroModel(message);
        return producer.send(SeatInventoryKafkaConfiguration.RESULTS, model.getBookingId(), model).thenApply(result -> null);
    }
}
