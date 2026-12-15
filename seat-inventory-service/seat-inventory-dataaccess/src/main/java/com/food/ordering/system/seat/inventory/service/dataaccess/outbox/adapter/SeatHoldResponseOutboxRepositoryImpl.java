package com.food.ordering.system.seat.inventory.service.dataaccess.outbox.adapter;

import com.food.ordering.system.outbox.OutboxStatus;
import com.food.ordering.system.seat.inventory.service.dataaccess.outbox.mapper.SeatHoldResponseOutboxDataAccessMapper;
import com.food.ordering.system.seat.inventory.service.dataaccess.outbox.repository.SeatHoldResponseOutboxJpaRepository;
import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.repository.SeatHoldResponseOutboxRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class SeatHoldResponseOutboxRepositoryImpl implements SeatHoldResponseOutboxRepository {
    private final SeatHoldResponseOutboxJpaRepository repository;
    private final SeatHoldResponseOutboxDataAccessMapper mapper;

    public SeatHoldResponseOutboxRepositoryImpl(SeatHoldResponseOutboxJpaRepository repository, SeatHoldResponseOutboxDataAccessMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void save(SeatHoldResponseOutboxMessage message) {
        repository.save(mapper.outboxMessageToOutboxEntity(message));
    }

    @Override
    public Optional<SeatHoldResponseOutboxMessage> findNextByOutboxStatus(OutboxStatus status) {
        return repository.findFirstByOutboxStatusOrderByCreatedAtAscIdAsc(status)
                .map(mapper::outboxEntityToOutboxMessage);
    }

    @Override
    public int deleteByOutboxStatus(OutboxStatus status) {
        return repository.deleteByOutboxStatus(status);
    }
}
