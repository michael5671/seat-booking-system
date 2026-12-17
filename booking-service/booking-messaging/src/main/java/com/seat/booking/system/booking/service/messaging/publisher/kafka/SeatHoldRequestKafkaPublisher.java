package com.seat.booking.system.booking.service.messaging.publisher.kafka;

import com.seat.booking.system.kafka.producer.service.KafkaProducer;
import com.seat.booking.system.kafka.ticket.avro.model.SeatHoldMessage;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.ports.output.message.publisher.SeatHoldRequestMessagePublisher;
import com.seat.booking.system.booking.service.messaging.config.BookingKafkaConfiguration;
import com.seat.booking.system.booking.service.messaging.mapper.SeatHoldRequestMessagingDataMapper;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
class SeatHoldRequestKafkaPublisher implements SeatHoldRequestMessagePublisher {
    private final KafkaProducer<String, SeatHoldMessage> producer;
    private final SeatHoldRequestMessagingDataMapper mapper;

    SeatHoldRequestKafkaPublisher(KafkaProducer<String, SeatHoldMessage> producer, SeatHoldRequestMessagingDataMapper mapper) {
        this.producer = producer;
        this.mapper = mapper;
    }

    @Override
    public CompletableFuture<Void> publish(SeatHoldRequestOutboxMessage message) {
        SeatHoldMessage model = mapper.outboxMessageToAvroModel(message);
        return producer.send(BookingKafkaConfiguration.COMMANDS, model.getBookingId(), model).thenApply(result -> null);
    }
}
