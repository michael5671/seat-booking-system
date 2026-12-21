package com.seat.booking.system.payment.service.messaging.mapper;

import com.seat.booking.system.domain.valueobject.PaymentRequestStatus;
import com.seat.booking.system.kafka.ticket.avro.model.PaymentRequestAvroModel;
import com.seat.booking.system.kafka.ticket.avro.model.PaymentResponseAvroModel;
import com.seat.booking.system.kafka.ticket.avro.model.PaymentStatus;
import com.seat.booking.system.payment.service.domain.dto.PaymentRequest;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingEventPayload;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PaymentMessagingDataMapper {

    public PaymentRequest paymentRequestAvroModelToPaymentRequest(PaymentRequestAvroModel paymentRequestAvroModel) {
        return PaymentRequest.builder()
                .id(paymentRequestAvroModel.getId())
                .sagaId(paymentRequestAvroModel.getSagaId())
                .customerId(paymentRequestAvroModel.getCustomerId())
                .bookingId(paymentRequestAvroModel.getBookingId())
                .price(paymentRequestAvroModel.getPrice())
                .createdAt(paymentRequestAvroModel.getCreatedAt())
                .paymentRequestStatus(PaymentRequestStatus.valueOf(paymentRequestAvroModel.getPaymentRequestStatus().name()))
                .build();
    }

    public PaymentResponseAvroModel bookingEventPayloadToPaymentResponseAvroModel(String sagaId,
                                                                                BookingEventPayload bookingEventPayload) {
        return PaymentResponseAvroModel.newBuilder()
                .setId(UUID.randomUUID().toString())
                .setSagaId(sagaId)
                .setPaymentId(bookingEventPayload.getPaymentId())
                .setCustomerId(bookingEventPayload.getCustomerId())
                .setBookingId(bookingEventPayload.getBookingId())
                .setPrice(bookingEventPayload.getPrice())
                .setCreatedAt(bookingEventPayload.getCreatedAt().toInstant())//??
                .setPaymentStatus(PaymentStatus.valueOf(bookingEventPayload.getPaymentStatus()))
                .setFailureMessages(bookingEventPayload.getFailureMessages())
                .build();
    }
}
