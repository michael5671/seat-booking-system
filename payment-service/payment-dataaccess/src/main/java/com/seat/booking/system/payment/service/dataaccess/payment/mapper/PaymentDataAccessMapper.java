package com.seat.booking.system.payment.service.dataaccess.payment.mapper;

import com.seat.booking.system.domain.valueobject.CustomerId;
import com.seat.booking.system.domain.valueobject.Money;
import com.seat.booking.system.domain.valueobject.BookingId;
import com.seat.booking.system.payment.service.dataaccess.payment.entity.PaymentEntity;
import com.seat.booking.system.payment.service.domain.entity.Payment;
import com.seat.booking.system.payment.service.domain.valueobject.PaymentId;
import org.springframework.stereotype.Component;

@Component
public class PaymentDataAccessMapper {

    public PaymentEntity paymentToPaymentEntity(Payment payment) {
        return PaymentEntity.builder()
                .id(payment.getId().getValue())
                .customerId(payment.getCustomerId().getValue())
                .bookingId(payment.getBookingId().getValue())
                .price(payment.getPrice().getAmount())
                .status(payment.getPaymentStatus())
                .createdAt(payment.getCreatedAt())
                .build();
    }

    public Payment paymentEntityToPayment(PaymentEntity paymentEntity) {
        return Payment.builder()
                .paymentId(new PaymentId(paymentEntity.getId()))
                .customerId(new CustomerId(paymentEntity.getCustomerId()))
                .bookingId(new BookingId(paymentEntity.getBookingId()))
                .price(new Money(paymentEntity.getPrice()))
                .createdAt(paymentEntity.getCreatedAt())
                .build();
    }

}
