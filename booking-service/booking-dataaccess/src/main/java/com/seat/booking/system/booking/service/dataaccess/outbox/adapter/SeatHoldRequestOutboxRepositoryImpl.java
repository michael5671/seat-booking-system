package com.seat.booking.system.booking.service.dataaccess.outbox.adapter;

import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.booking.service.dataaccess.outbox.mapper.SeatHoldRequestOutboxDataAccessMapper;
import com.seat.booking.system.booking.service.dataaccess.outbox.repository.SeatHoldRequestOutboxJpaRepository;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.ports.output.repository.SeatHoldRequestOutboxRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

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
    public List<SeatHoldRequestOutboxMessage> findBatchByOutboxStatus(OutboxStatus status) {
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
