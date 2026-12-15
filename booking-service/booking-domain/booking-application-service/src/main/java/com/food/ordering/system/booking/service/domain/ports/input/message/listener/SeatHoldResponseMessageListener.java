package com.food.ordering.system.booking.service.domain.ports.input.message.listener;

import com.food.ordering.system.booking.service.domain.valueobject.SeatHoldOutcome;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface SeatHoldResponseMessageListener {
    void applySeatResult(Result result);

    record Result(UUID bookingId, UUID performanceId, List<String> seats, long amountMinor,
                  String currency, SeatHoldOutcome outcome, OffsetDateTime expiresAt, String reason) {}
}
