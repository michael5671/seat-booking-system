package com.seat.booking.system.seat.inventory.service.domain.ports.output.repository;

import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;

import java.util.Optional;

public interface SeatHoldResponseOutboxRepository {
    void save(SeatHoldResponseOutboxMessage message);
    Optional<SeatHoldResponseOutboxMessage> findNextByOutboxStatus(OutboxStatus status);
    int deleteByOutboxStatus(OutboxStatus status);
}
