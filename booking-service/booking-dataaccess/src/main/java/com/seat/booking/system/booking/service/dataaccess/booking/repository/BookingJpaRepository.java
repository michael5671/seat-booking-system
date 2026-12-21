package com.seat.booking.system.booking.service.dataaccess.booking.repository;

import com.seat.booking.system.booking.service.dataaccess.booking.entity.BookingEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface BookingJpaRepository extends JpaRepository<BookingEntity, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO booking (id, customer_id, performance_id, seat_codes, amount_minor, currency, status)
            VALUES (:id, :customerId, :performanceId, :seatCodes, :amountMinor, :currency, :status)
            ON CONFLICT (id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("customerId") UUID customerId,
                       @Param("performanceId") UUID performanceId, @Param("seatCodes") String seatCodes,
                       @Param("amountMinor") long amountMinor, @Param("currency") String currency,
                       @Param("status") String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select booking from BookingEntity booking where booking.id = :id")
    Optional<BookingEntity> findByIdForUpdate(@Param("id") UUID id);

    @Transactional(readOnly = true)
    Optional<BookingEntity> findByIdAndCustomerId(UUID id, UUID customerId);
}
