package com.food.ordering.system.booking.service.domain.ports.output.repository;

import com.food.ordering.system.outbox.OutboxStatus;
import com.food.ordering.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;

import java.util.Optional;

public interface SeatHoldRequestOutboxRepository {
    void save(SeatHoldRequestOutboxMessage message);
    Optional<SeatHoldRequestOutboxMessage> findNextByOutboxStatus(OutboxStatus status);
    int deleteByOutboxStatus(OutboxStatus status);
}
