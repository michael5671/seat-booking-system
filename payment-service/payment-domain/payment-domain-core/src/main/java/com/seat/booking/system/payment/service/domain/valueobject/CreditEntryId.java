package com.seat.booking.system.payment.service.domain.valueobject;

import com.seat.booking.system.domain.valueobject.BaseId;

import java.util.UUID;

public class CreditEntryId extends BaseId<UUID> {
    public CreditEntryId(UUID value) {
        super(value);
    }
}
