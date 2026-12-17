package com.seat.booking.system.payment.service.domain.valueobject;

import com.seat.booking.system.domain.valueobject.BaseId;

import java.util.UUID;

public class CreditHistoryId extends BaseId<UUID> {
    public CreditHistoryId(UUID value) {
        super(value);
    }
}
