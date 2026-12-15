package com.food.ordering.system.seat.inventory.service.domain.ports.input.message.listener;

import java.util.List;
import java.util.UUID;

public interface SeatHoldRequestMessageListener {
    void receive(Command command);

    record Command(UUID messageId, UUID bookingId, UUID performanceId, Action action,
                   List<String> seats, long amountMinor, String currency) {}

    enum Action { HOLD, RELEASE, CONFIRM }
}
