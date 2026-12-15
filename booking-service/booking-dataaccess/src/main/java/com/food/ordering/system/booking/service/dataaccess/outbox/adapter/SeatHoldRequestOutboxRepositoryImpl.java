package com.food.ordering.system.booking.service.dataaccess.outbox.adapter;

import com.food.ordering.system.outbox.OutboxStatus;
import com.food.ordering.system.booking.service.dataaccess.outbox.mapper.SeatHoldRequestOutboxDataAccessMapper;
import com.food.ordering.system.booking.service.dataaccess.outbox.repository.SeatHoldRequestOutboxJpaRepository;
import com.food.ordering.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import com.food.ordering.system.booking.service.domain.ports.output.repository.SeatHoldRequestOutboxRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class SeatHoldRequestOutboxRepositoryImpl implements SeatHoldRequestOutboxRepository {
    private final SeatHoldRequestOutboxJpaRepository repository;
    private final SeatHoldRequestOutboxDataAccessMapper mapper;

    public SeatHoldRequestOutboxRepositoryImpl(SeatHoldRequestOutboxJpaRepository repository, SeatHoldRequestOutboxDataAccessMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void save(SeatHoldRequestOutboxMessage message) {
        repository.save(mapper.outboxMessageToOutboxEntity(message));
    }

    @Override
    public Optional<SeatHoldRequestOutboxMessage> findNextByOutboxStatus(OutboxStatus status) {
        return repository.findFirstByOutboxStatusOrderByCreatedAtAscIdAsc(status)
                .map(mapper::outboxEntityToOutboxMessage);
    }

    @Override
    public int deleteByOutboxStatus(OutboxStatus status) {
        return repository.deleteByOutboxStatus(status);
    }
}
