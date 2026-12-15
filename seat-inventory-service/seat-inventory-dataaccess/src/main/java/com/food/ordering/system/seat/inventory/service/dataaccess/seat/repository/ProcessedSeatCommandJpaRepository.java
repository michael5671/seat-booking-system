package com.food.ordering.system.seat.inventory.service.dataaccess.seat.repository;

import com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity.ProcessedSeatCommandEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ProcessedSeatCommandJpaRepository extends Repository<ProcessedSeatCommandEntity, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO processed_seat_command (message_id) VALUES (:id)
            ON CONFLICT (message_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID messageId);
}
