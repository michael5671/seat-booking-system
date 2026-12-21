package com.seat.booking.system.payment.service.messaging.publisher.kafka;

import com.seat.booking.system.kafka.ticket.avro.model.PaymentResponseAvroModel;
import com.seat.booking.system.kafka.producer.KafkaMessageHelper;
import com.seat.booking.system.kafka.producer.service.KafkaProducer;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.domain.config.PaymentServiceConfigData;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingEventPayload;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;
import com.seat.booking.system.payment.service.domain.ports.output.message.publisher.PaymentResponseMessagePublisher;
import com.seat.booking.system.payment.service.messaging.mapper.PaymentMessagingDataMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.BiConsumer;

@Slf4j
@Component
public class PaymentEventKafkaPublisher implements PaymentResponseMessagePublisher {

    private final PaymentMessagingDataMapper paymentMessagingDataMapper;
    private final KafkaProducer<String, PaymentResponseAvroModel> kafkaProducer;
    private final PaymentServiceConfigData paymentServiceConfigData;
    private final KafkaMessageHelper kafkaMessageHelper;

    public PaymentEventKafkaPublisher(PaymentMessagingDataMapper paymentMessagingDataMapper,
                                      KafkaProducer<String, PaymentResponseAvroModel> kafkaProducer,
                                      PaymentServiceConfigData paymentServiceConfigData,
                                      KafkaMessageHelper kafkaMessageHelper) {
        this.paymentMessagingDataMapper = paymentMessagingDataMapper;
        this.kafkaProducer = kafkaProducer;
        this.paymentServiceConfigData = paymentServiceConfigData;
        this.kafkaMessageHelper = kafkaMessageHelper;
    }

    @Override
    public void publish(BookingOutboxMessage bookingOutboxMessage,
                        BiConsumer<BookingOutboxMessage, OutboxStatus> outboxCallback) {
        BookingEventPayload bookingEventPayload =
                kafkaMessageHelper.getEventPayload(bookingOutboxMessage.getPayload(), BookingEventPayload.class);

        String sagaId = bookingOutboxMessage.getSagaId().toString();

        log.info("Received BookingOutboxMessage for booking id: {} and saga id: {}",
                bookingEventPayload.getBookingId(),
                sagaId);

        try {
            PaymentResponseAvroModel paymentResponseAvroModel = paymentMessagingDataMapper
                    .bookingEventPayloadToPaymentResponseAvroModel(sagaId, bookingEventPayload);

            kafkaProducer.send(paymentServiceConfigData.getPaymentResponseTopicName(),
                    sagaId,
                    paymentResponseAvroModel)
                    .whenComplete(kafkaMessageHelper.getKafkaCallback(paymentServiceConfigData.getPaymentResponseTopicName(),
                            paymentResponseAvroModel,
                            bookingOutboxMessage,
                            outboxCallback,
                            bookingEventPayload.getBookingId(),
                            "PaymentResponseAvroModel"))
                    .thenAccept(result -> log.info("PaymentResponseAvroModel sent to kafka for booking id: {} and saga id: {}",
                            paymentResponseAvroModel.getBookingId(), sagaId));
        } catch (Exception e) {
            log.error("Error while sending PaymentRequestAvroModel message" +
                            " to kafka with booking id: {} and saga id: {}, error: {}",
                    bookingEventPayload.getBookingId(), sagaId, e.getMessage());
        }
    }
}
