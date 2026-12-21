package com.seat.booking.system.booking.service.domain.outbox.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestEventPayload;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.ports.output.repository.PaymentRequestOutboxRepository;
import com.seat.booking.system.outbox.OutboxStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
public class PaymentRequestOutboxHelper {
    private final PaymentRequestOutboxRepository repository;
    private final ObjectMapper objectMapper;

    public PaymentRequestOutboxHelper(PaymentRequestOutboxRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void savePaymentRequestOutboxMessage(PaymentRequestEventPayload payload) {
        try {
            repository.save(new PaymentRequestOutboxMessage(payload.messageId(), payload.bookingId(),
                    OffsetDateTime.now(ZoneOffset.UTC), null, objectMapper.writeValueAsString(payload),
                    OutboxStatus.STARTED, null));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not create PaymentRequestEventPayload JSON", failure);
        }
    }

    @Transactional
    public List<PaymentRequestOutboxMessage> getStartedOutboxMessages() {
        return repository.findBatchByOutboxStatus(OutboxStatus.STARTED);
    }

    @Transactional
    public void completeOutboxMessage(PaymentRequestOutboxMessage message) {
        repository.save(message.complete(OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Transactional
    public int deleteCompletedOutboxMessages() {
        return repository.deleteByOutboxStatus(OutboxStatus.COMPLETED);
    }
}
