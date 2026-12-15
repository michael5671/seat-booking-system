package com.food.ordering.system.booking.service.domain.outbox.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.food.ordering.system.outbox.OutboxStatus;
import com.food.ordering.system.booking.service.domain.outbox.model.SeatHoldRequestEventPayload;
import com.food.ordering.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import com.food.ordering.system.booking.service.domain.ports.output.repository.SeatHoldRequestOutboxRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Component
public class SeatHoldRequestOutboxHelper {
    private final SeatHoldRequestOutboxRepository repository;
    private final ObjectMapper objectMapper;

    public SeatHoldRequestOutboxHelper(SeatHoldRequestOutboxRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void saveSeatHoldRequestOutboxMessage(SeatHoldRequestEventPayload payload) {
        try {
            repository.save(new SeatHoldRequestOutboxMessage(payload.messageId(), payload.bookingId(),
                    OffsetDateTime.now(ZoneOffset.UTC), null, objectMapper.writeValueAsString(payload),
                    OutboxStatus.STARTED, null));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not create SeatHoldRequestEventPayload JSON", failure);
        }
    }

    @Transactional
    public Optional<SeatHoldRequestOutboxMessage> getStartedOutboxMessage() {
        return repository.findNextByOutboxStatus(OutboxStatus.STARTED);
    }

    @Transactional
    public void completeOutboxMessage(SeatHoldRequestOutboxMessage message) {
        repository.save(message.complete(OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Transactional
    public int deleteCompletedOutboxMessages() {
        return repository.deleteByOutboxStatus(OutboxStatus.COMPLETED);
    }
}
