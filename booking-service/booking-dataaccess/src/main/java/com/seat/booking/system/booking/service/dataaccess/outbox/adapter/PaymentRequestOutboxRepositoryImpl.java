package com.seat.booking.system.booking.service.dataaccess.outbox.adapter;

import com.seat.booking.system.booking.service.dataaccess.outbox.mapper.PaymentRequestOutboxDataAccessMapper;
import com.seat.booking.system.booking.service.dataaccess.outbox.repository.PaymentRequestOutboxJpaRepository;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.ports.output.repository.PaymentRequestOutboxRepository;
import com.seat.booking.system.outbox.OutboxStatus;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PaymentRequestOutboxRepositoryImpl implements PaymentRequestOutboxRepository {
    private final PaymentRequestOutboxJpaRepository repository;
    private final PaymentRequestOutboxDataAccessMapper mapper;

    public PaymentRequestOutboxRepositoryImpl(PaymentRequestOutboxJpaRepository repository,
                                              PaymentRequestOutboxDataAccessMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void save(PaymentRequestOutboxMessage message) {
        repository.save(mapper.toEntity(message));
    }

    @Override
    public List<PaymentRequestOutboxMessage> findBatchByOutboxStatus(OutboxStatus status) {
        return repository.findTop50ByOutboxStatusOrderByCreatedAtAscIdAsc(status).stream().map(mapper::toMessage).toList();
    }

    @Override
    public int deleteByOutboxStatus(OutboxStatus status) {
        return repository.deleteByOutboxStatus(status);
    }
}
