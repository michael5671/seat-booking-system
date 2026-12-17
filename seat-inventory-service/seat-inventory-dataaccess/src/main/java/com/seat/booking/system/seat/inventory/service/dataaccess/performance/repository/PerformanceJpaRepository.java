package com.seat.booking.system.seat.inventory.service.dataaccess.performance.repository;

import com.seat.booking.system.seat.inventory.service.dataaccess.performance.entity.PerformanceEntity;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

public interface PerformanceJpaRepository extends Repository<PerformanceEntity, UUID> {
    Optional<PerformanceEntity> findById(UUID id);
}
