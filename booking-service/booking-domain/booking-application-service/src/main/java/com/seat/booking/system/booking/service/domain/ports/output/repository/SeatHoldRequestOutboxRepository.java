package com.seat.booking.system.booking.service.domain.ports.output.repository;

import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;

import java.util.Optional;

public interface SeatHoldRequestOutboxRepository {
    void save(SeatHoldRequestOutboxMessage message);
    Optional<SeatHoldRequestOutboxMessage> findNextByOutboxStatus(OutboxStatus status);
    int deleteByOutboxStatus(OutboxStatus status);
}
