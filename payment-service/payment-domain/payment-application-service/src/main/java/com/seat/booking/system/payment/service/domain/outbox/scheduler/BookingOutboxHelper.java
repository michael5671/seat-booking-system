package com.seat.booking.system.payment.service.domain.outbox.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.domain.exception.PaymentDomainException;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingEventPayload;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;
import com.seat.booking.system.payment.service.domain.ports.output.repository.BookingOutboxRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.seat.booking.system.domain.DomainConstants.UTC;
import static com.seat.booking.system.saga.booking.SagaConstants.BOOKING_SAGA_NAME;

@Slf4j
@Component
public class BookingOutboxHelper {

    private final BookingOutboxRepository bookingOutboxRepository;
    private final ObjectMapper objectMapper;

    public BookingOutboxHelper(BookingOutboxRepository bookingOutboxRepository, ObjectMapper objectMapper) {
        this.bookingOutboxRepository = bookingOutboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Optional<BookingOutboxMessage> getCompletedBookingOutboxMessageBySagaIdAndPaymentStatus(UUID sagaId,
                                                                                               PaymentStatus
                                                                                                       paymentStatus) {
        return bookingOutboxRepository.findByTypeAndSagaIdAndPaymentStatusAndOutboxStatus(BOOKING_SAGA_NAME, sagaId,
                paymentStatus, OutboxStatus.COMPLETED);
    }

    @Transactional(readOnly = true)
    public Optional<List<BookingOutboxMessage>> getBookingOutboxMessageByOutboxStatus(OutboxStatus outboxStatus) {
        return bookingOutboxRepository.findByTypeAndOutboxStatus(BOOKING_SAGA_NAME, outboxStatus);
    }

    @Transactional
    public void deleteBookingOutboxMessageByOutboxStatus(OutboxStatus outboxStatus) {
        bookingOutboxRepository.deleteByTypeAndOutboxStatus(BOOKING_SAGA_NAME, outboxStatus);
    }

    @Transactional
    public void saveBookingOutboxMessage(BookingEventPayload bookingEventPayload,
                                       PaymentStatus paymentStatus,
                                       OutboxStatus outboxStatus,
                                       UUID sagaId) {
        save(BookingOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .createdAt(bookingEventPayload.getCreatedAt())
                .processedAt(ZonedDateTime.now(ZoneId.of(UTC)))
                .type(BOOKING_SAGA_NAME)
                .payload(createPayload(bookingEventPayload))
                .paymentStatus(paymentStatus)
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional
    public void updateOutboxMessage(BookingOutboxMessage bookingOutboxMessage, OutboxStatus outboxStatus) {
        bookingOutboxMessage.setOutboxStatus(outboxStatus);
        save(bookingOutboxMessage);
        log.info("Booking outbox table status is updated as: {}", outboxStatus.name());
    }

    private String createPayload(BookingEventPayload bookingEventPayload) {
        try {
            return objectMapper.writeValueAsString(bookingEventPayload);
        } catch (JsonProcessingException e) {
            log.error("Could not create BookingEventPayload json!", e);
            throw new PaymentDomainException("Could not create BookingEventPayload json!", e);
        }
    }

    private void save(BookingOutboxMessage bookingOutboxMessage) {
        BookingOutboxMessage response = bookingOutboxRepository.save(bookingOutboxMessage);
        if (response == null) {
            log.error("Could not save BookingOutboxMessage!");
            throw new PaymentDomainException("Could not save BookingOutboxMessage!");
        }
        log.info("BookingOutboxMessage is saved with id: {}", bookingOutboxMessage.getId());
    }
}
