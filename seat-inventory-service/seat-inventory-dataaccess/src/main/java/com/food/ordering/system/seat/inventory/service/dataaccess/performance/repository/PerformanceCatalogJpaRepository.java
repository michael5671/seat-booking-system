package com.food.ordering.system.seat.inventory.service.dataaccess.performance.repository;

import com.food.ordering.system.seat.inventory.service.dataaccess.performance.entity.PerformanceCatalogViewEntity;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

public interface PerformanceCatalogJpaRepository extends Repository<PerformanceCatalogViewEntity, String> {
    List<PerformanceCatalogViewEntity> findByPerformanceIdOrderBySeatCodeAsc(UUID performanceId);
}
