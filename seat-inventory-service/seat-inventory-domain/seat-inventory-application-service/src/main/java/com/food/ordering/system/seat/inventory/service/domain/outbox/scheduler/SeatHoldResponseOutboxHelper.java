package com.food.ordering.system.seat.inventory.service.domain.outbox.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.food.ordering.system.outbox.OutboxStatus;
import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseEventPayload;
import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseOutboxMessage;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.repository.SeatHoldResponseOutboxRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Component
public class SeatHoldResponseOutboxHelper {
    private final SeatHoldResponseOutboxRepository repository;
    private final ObjectMapper objectMapper;

    public SeatHoldResponseOutboxHelper(SeatHoldResponseOutboxRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void saveSeatHoldResponseOutboxMessage(SeatHoldResponseEventPayload payload) {
        try {
            repository.save(new SeatHoldResponseOutboxMessage(payload.messageId(), payload.bookingId(),
                    OffsetDateTime.now(ZoneOffset.UTC), null, objectMapper.writeValueAsString(payload),
                    OutboxStatus.STARTED, null));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not create SeatHoldResponseEventPayload JSON", failure);
        }
    }

    @Transactional
    public Optional<SeatHoldResponseOutboxMessage> getStartedOutboxMessage() {
        return repository.findNextByOutboxStatus(OutboxStatus.STARTED);
    }

    @Transactional
    public void completeOutboxMessage(SeatHoldResponseOutboxMessage message) {
        repository.save(message.complete(OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Transactional
    public int deleteCompletedOutboxMessages() {
        return repository.deleteByOutboxStatus(OutboxStatus.COMPLETED);
    }
}
