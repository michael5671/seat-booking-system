package com.seat.booking.system.seat.inventory.service.dataaccess.outbox.repository;

import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.seat.inventory.service.dataaccess.outbox.entity.SeatHoldResponseOutboxEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SeatHoldResponseOutboxJpaRepository extends JpaRepository<SeatHoldResponseOutboxEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<SeatHoldResponseOutboxEntity> findTop50ByOutboxStatusOrderByCreatedAtAscIdAsc(OutboxStatus status);

    @Modifying
    @Query("delete from SeatHoldResponseOutboxEntity entry where entry.outboxStatus = :status")
    int deleteByOutboxStatus(@Param("status") OutboxStatus status);
}
