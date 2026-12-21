package com.seat.booking.system.payment.service.domain.dto;

import com.seat.booking.system.domain.valueobject.PaymentRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class PaymentRequest {
    private String id;
    private String sagaId;
    private String bookingId;
    private String customerId;
    private BigDecimal price;
    private Instant createdAt;
    private PaymentRequestStatus paymentRequestStatus;

    public void setPaymentRequestStatus(PaymentRequestStatus paymentRequestStatus) {
        this.paymentRequestStatus = paymentRequestStatus;
    }
}
