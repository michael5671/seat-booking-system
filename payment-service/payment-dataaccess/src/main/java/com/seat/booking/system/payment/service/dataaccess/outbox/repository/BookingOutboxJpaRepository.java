package com.seat.booking.system.payment.service.dataaccess.outbox.repository;

import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.dataaccess.outbox.entity.BookingOutboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingOutboxJpaRepository extends JpaRepository<BookingOutboxEntity, UUID> {

    Optional<List<BookingOutboxEntity>> findByTypeAndOutboxStatus(String type, OutboxStatus outboxStatus);

    Optional<BookingOutboxEntity> findByTypeAndSagaIdAndPaymentStatusAndOutboxStatus(String type,
                                                                    UUID sagaId,
                                                                    PaymentStatus paymentStatus,
                                                                    OutboxStatus outboxStatus);

    void deleteByTypeAndOutboxStatus(String type, OutboxStatus outboxStatus);

}
