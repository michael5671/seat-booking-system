package com.food.ordering.system.seat.inventory.service.dataaccess.seat.repository;

import com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity.SeatHoldEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SeatHoldJpaRepository extends JpaRepository<SeatHoldEntity, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO seat_hold (booking_id, performance_id, seat_codes, expires_at, state)
            VALUES (:bookingId, :performanceId, :seatCodes, clock_timestamp(), 'REJECTED')
            ON CONFLICT (booking_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("bookingId") UUID bookingId, @Param("performanceId") UUID performanceId,
                       @Param("seatCodes") String seatCodes);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select hold from SeatHoldEntity hold where hold.bookingId = :id")
    Optional<SeatHoldEntity> findByIdForUpdate(@Param("id") UUID id);

    @Query(value = """
            SELECT * FROM seat_hold
            WHERE state = 'ACTIVE' AND expires_at <= clock_timestamp()
            ORDER BY expires_at, booking_id
            LIMIT 50 FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<SeatHoldEntity> findExpiredForUpdate();

    @Query(value = "SELECT CAST(EXTRACT(EPOCH FROM clock_timestamp()) * 1000000 AS bigint)", nativeQuery = true)
    long currentDatabaseTimeInMicros();
}
