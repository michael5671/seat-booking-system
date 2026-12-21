package com.seat.booking.system.payment.service.dataaccess.outbox.adapter;

import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.dataaccess.outbox.exception.BookingOutboxNotFoundException;
import com.seat.booking.system.payment.service.dataaccess.outbox.mapper.BookingOutboxDataAccessMapper;
import com.seat.booking.system.payment.service.dataaccess.outbox.repository.BookingOutboxJpaRepository;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;
import com.seat.booking.system.payment.service.domain.ports.output.repository.BookingOutboxRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class BookingOutboxRepositoryImpl implements BookingOutboxRepository {

    private final BookingOutboxJpaRepository bookingOutboxJpaRepository;
    private final BookingOutboxDataAccessMapper bookingOutboxDataAccessMapper;

    public BookingOutboxRepositoryImpl(BookingOutboxJpaRepository bookingOutboxJpaRepository,
                                     BookingOutboxDataAccessMapper bookingOutboxDataAccessMapper) {
        this.bookingOutboxJpaRepository = bookingOutboxJpaRepository;
        this.bookingOutboxDataAccessMapper = bookingOutboxDataAccessMapper;
    }

    @Override
    public BookingOutboxMessage save(BookingOutboxMessage bookingPaymentOutboxMessage) {
        return bookingOutboxDataAccessMapper
                .bookingOutboxEntityToBookingOutboxMessage(bookingOutboxJpaRepository
                        .save(bookingOutboxDataAccessMapper
                                .bookingOutboxMessageToOutboxEntity(bookingPaymentOutboxMessage)));
    }

    @Override
    public Optional<List<BookingOutboxMessage>> findByTypeAndOutboxStatus(String sagaType, OutboxStatus outboxStatus) {
        return Optional.of(bookingOutboxJpaRepository.findByTypeAndOutboxStatus(sagaType, outboxStatus)
                .orElseThrow(() -> new BookingOutboxNotFoundException("Approval outbox object " +
                        "cannot be found for saga type " + sagaType))
                .stream()
                .map(bookingOutboxDataAccessMapper::bookingOutboxEntityToBookingOutboxMessage)
                .collect(Collectors.toList()));
    }

    @Override
    public Optional<BookingOutboxMessage> findByTypeAndSagaIdAndPaymentStatusAndOutboxStatus(String sagaType,
                                                                            UUID sagaId,
                                                                            PaymentStatus paymentStatus,
                                                                            OutboxStatus outboxStatus) {
        return bookingOutboxJpaRepository.findByTypeAndSagaIdAndPaymentStatusAndOutboxStatus(sagaType, sagaId,
                        paymentStatus, outboxStatus)
                .map(bookingOutboxDataAccessMapper::bookingOutboxEntityToBookingOutboxMessage);
    }

    @Override
    public void deleteByTypeAndOutboxStatus(String sagaType, OutboxStatus outboxStatus) {
        bookingOutboxJpaRepository.deleteByTypeAndOutboxStatus(sagaType, outboxStatus);
    }
}
