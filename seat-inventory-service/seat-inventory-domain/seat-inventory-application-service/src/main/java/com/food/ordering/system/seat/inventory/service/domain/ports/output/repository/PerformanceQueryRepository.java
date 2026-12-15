package com.food.ordering.system.seat.inventory.service.domain.ports.output.repository;

import com.food.ordering.system.seat.inventory.service.domain.dto.PerformanceView;

import java.util.Optional;
import java.util.UUID;

public interface PerformanceQueryRepository {
    Optional<PerformanceView> findById(UUID performanceId);
}
