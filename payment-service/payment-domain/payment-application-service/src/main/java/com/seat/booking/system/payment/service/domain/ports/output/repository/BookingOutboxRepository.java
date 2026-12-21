package com.seat.booking.system.payment.service.domain.ports.output.repository;

import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingOutboxRepository {
    BookingOutboxMessage save(BookingOutboxMessage bookingOutboxMessage);

    Optional<List<BookingOutboxMessage>> findByTypeAndOutboxStatus(String type, OutboxStatus status);

    Optional<BookingOutboxMessage> findByTypeAndSagaIdAndPaymentStatusAndOutboxStatus(String type,
                                                                                    UUID sagaId,
                                                                                    PaymentStatus paymentStatus,
                                                                                    OutboxStatus outboxStatus);
    void deleteByTypeAndOutboxStatus(String type, OutboxStatus status);
}
