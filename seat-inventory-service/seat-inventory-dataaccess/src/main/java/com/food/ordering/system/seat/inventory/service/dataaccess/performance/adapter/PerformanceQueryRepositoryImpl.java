package com.food.ordering.system.seat.inventory.service.dataaccess.performance.adapter;

import com.food.ordering.system.seat.inventory.service.dataaccess.performance.mapper.PerformanceCatalogDataAccessMapper;
import com.food.ordering.system.seat.inventory.service.dataaccess.performance.repository.PerformanceCatalogJpaRepository;
import com.food.ordering.system.seat.inventory.service.domain.dto.PerformanceView;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.repository.PerformanceQueryRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class PerformanceQueryRepositoryImpl implements PerformanceQueryRepository {
    private final PerformanceCatalogJpaRepository repository;
    private final PerformanceCatalogDataAccessMapper mapper;

    PerformanceQueryRepositoryImpl(PerformanceCatalogJpaRepository repository, PerformanceCatalogDataAccessMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<PerformanceView> findById(UUID performanceId) {
        var rows = repository.findByPerformanceIdOrderBySeatCodeAsc(performanceId);
        return rows.isEmpty() ? Optional.empty() : Optional.of(mapper.catalogRowsToPerformanceView(rows));
    }
}
