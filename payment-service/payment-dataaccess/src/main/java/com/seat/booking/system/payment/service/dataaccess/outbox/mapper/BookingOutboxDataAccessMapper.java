package com.seat.booking.system.payment.service.dataaccess.outbox.mapper;

import com.seat.booking.system.payment.service.dataaccess.outbox.entity.BookingOutboxEntity;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;
import org.springframework.stereotype.Component;

@Component
public class BookingOutboxDataAccessMapper {

    public BookingOutboxEntity bookingOutboxMessageToOutboxEntity(BookingOutboxMessage bookingOutboxMessage) {
        return BookingOutboxEntity.builder()
                .id(bookingOutboxMessage.getId())
                .sagaId(bookingOutboxMessage.getSagaId())
                .createdAt(bookingOutboxMessage.getCreatedAt())
                .type(bookingOutboxMessage.getType())
                .payload(bookingOutboxMessage.getPayload())
                .outboxStatus(bookingOutboxMessage.getOutboxStatus())
                .paymentStatus(bookingOutboxMessage.getPaymentStatus())
                .version(bookingOutboxMessage.getVersion())
                .build();
    }

    public BookingOutboxMessage bookingOutboxEntityToBookingOutboxMessage(BookingOutboxEntity paymentOutboxEntity) {
        return BookingOutboxMessage.builder()
                .id(paymentOutboxEntity.getId())
                .sagaId(paymentOutboxEntity.getSagaId())
                .createdAt(paymentOutboxEntity.getCreatedAt())
                .type(paymentOutboxEntity.getType())
                .payload(paymentOutboxEntity.getPayload())
                .outboxStatus(paymentOutboxEntity.getOutboxStatus())
                .paymentStatus(paymentOutboxEntity.getPaymentStatus())
                .version(paymentOutboxEntity.getVersion())
                .build();
    }

}
