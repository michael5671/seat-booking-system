package com.seat.booking.system.booking.service.messaging.publisher.kafka;

import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.ports.output.message.publisher.PaymentRequestMessagePublisher;
import com.seat.booking.system.booking.service.messaging.config.BookingKafkaConfiguration;
import com.seat.booking.system.booking.service.messaging.mapper.PaymentRequestMessagingDataMapper;
import com.seat.booking.system.kafka.producer.service.KafkaProducer;
import com.seat.booking.system.kafka.ticket.avro.model.PaymentRequestAvroModel;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
class PaymentRequestKafkaPublisher implements PaymentRequestMessagePublisher {
    private final KafkaProducer<String, PaymentRequestAvroModel> producer;
    private final PaymentRequestMessagingDataMapper mapper;

    PaymentRequestKafkaPublisher(KafkaProducer<String, PaymentRequestAvroModel> producer,
                                 PaymentRequestMessagingDataMapper mapper) {
        this.producer = producer;
        this.mapper = mapper;
    }

    @Override
    public CompletableFuture<Void> publish(PaymentRequestOutboxMessage message) {
        var model = mapper.outboxMessageToAvroModel(message);
        return producer.send(BookingKafkaConfiguration.PAYMENT_REQUESTS, model.getBookingId(), model)
                .thenApply(result -> null);
    }
}
