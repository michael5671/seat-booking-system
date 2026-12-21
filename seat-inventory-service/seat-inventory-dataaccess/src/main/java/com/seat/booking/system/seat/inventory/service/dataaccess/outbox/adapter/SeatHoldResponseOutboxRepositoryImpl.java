package com.seat.booking.system.seat.inventory.service.dataaccess.outbox.adapter;

import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.seat.inventory.service.dataaccess.outbox.mapper.SeatHoldResponseOutboxDataAccessMapper;
import com.seat.booking.system.seat.inventory.service.dataaccess.outbox.repository.SeatHoldResponseOutboxJpaRepository;
import com.seat.booking.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;
import com.seat.booking.system.seat.inventory.service.domain.ports.output.repository.SeatHoldResponseOutboxRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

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
    public List<SeatHoldResponseOutboxMessage> findBatchByOutboxStatus(OutboxStatus status) {
        return repository.findTop50ByOutboxStatusOrderByCreatedAtAscIdAsc(status)
                .stream()
                .map(mapper::outboxEntityToOutboxMessage)
                .toList();
    }

    @Override
    public int deleteByOutboxStatus(OutboxStatus status) {
        return repository.deleteByOutboxStatus(status);
    }
}
