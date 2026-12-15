package com.food.ordering.system.seat.inventory.service.dataaccess.outbox.repository;

import com.food.ordering.system.outbox.OutboxStatus;
import com.food.ordering.system.seat.inventory.service.dataaccess.outbox.entity.SeatHoldResponseOutboxEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SeatHoldResponseOutboxJpaRepository extends JpaRepository<SeatHoldResponseOutboxEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SeatHoldResponseOutboxEntity> findFirstByOutboxStatusOrderByCreatedAtAscIdAsc(OutboxStatus status);

    @Modifying
    @Query("delete from SeatHoldResponseOutboxEntity entry where entry.outboxStatus = :status")
    int deleteByOutboxStatus(@Param("status") OutboxStatus status);
}
