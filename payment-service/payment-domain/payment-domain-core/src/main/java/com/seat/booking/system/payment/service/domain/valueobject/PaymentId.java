package com.seat.booking.system.payment.service.domain.valueobject;

import com.seat.booking.system.domain.valueobject.BaseId;

import java.util.UUID;

public class PaymentId extends BaseId<UUID> {
    public PaymentId(UUID value) {
        super(value);
    }
}
