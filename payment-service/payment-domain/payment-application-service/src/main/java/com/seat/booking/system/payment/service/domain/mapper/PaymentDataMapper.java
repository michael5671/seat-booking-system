package com.seat.booking.system.payment.service.domain.mapper;

import com.seat.booking.system.domain.valueobject.CustomerId;
import com.seat.booking.system.domain.valueobject.Money;
import com.seat.booking.system.domain.valueobject.BookingId;
import com.seat.booking.system.payment.service.domain.dto.PaymentRequest;
import com.seat.booking.system.payment.service.domain.entity.Payment;
import com.seat.booking.system.payment.service.domain.event.PaymentEvent;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingEventPayload;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PaymentDataMapper {

    public Payment paymentRequestModelToPayment(PaymentRequest paymentRequest) {
        return Payment.builder()
                .bookingId(new BookingId(UUID.fromString(paymentRequest.getBookingId())))
                .customerId(new CustomerId(UUID.fromString(paymentRequest.getCustomerId())))
                .price(new Money(paymentRequest.getPrice()))
                .build();
    }

    public BookingEventPayload paymentEventToBookingEventPayload(PaymentEvent paymentEvent) {
        return BookingEventPayload.builder()
                .paymentId(paymentEvent.getPayment().getId().getValue().toString())
                .customerId(paymentEvent.getPayment().getCustomerId().getValue().toString())
                .bookingId(paymentEvent.getPayment().getBookingId().getValue().toString())
                .price(paymentEvent.getPayment().getPrice().getAmount())
                .createdAt(paymentEvent.getCreatedAt())
                .paymentStatus(paymentEvent.getPayment().getPaymentStatus().name())
                .failureMessages(paymentEvent.getFailureMessages())
                .build();
    }
}
