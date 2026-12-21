package com.seat.booking.system.booking.service.domain.ports.input.message.listener;

import com.seat.booking.system.domain.valueobject.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentResponseMessageListener {
    void applyPaymentResult(Result result);

    record Result(UUID sagaId, UUID bookingId, UUID customerId, BigDecimal price,
                  PaymentStatus status, String reason) {}
}
