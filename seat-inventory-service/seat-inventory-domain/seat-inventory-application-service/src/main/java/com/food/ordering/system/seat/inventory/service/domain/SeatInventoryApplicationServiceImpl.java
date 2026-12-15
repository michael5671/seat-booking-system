package com.food.ordering.system.seat.inventory.service.domain;

import com.food.ordering.system.seat.inventory.service.domain.dto.PerformanceView;
import com.food.ordering.system.seat.inventory.service.domain.ports.input.service.SeatInventoryApplicationService;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.repository.PerformanceQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
class SeatInventoryApplicationServiceImpl implements SeatInventoryApplicationService {
    private final PerformanceQueryRepository queries;

    SeatInventoryApplicationServiceImpl(PerformanceQueryRepository queries) {
        this.queries = queries;
    }

    @Override
    @Transactional(readOnly = true)
    public PerformanceView find(UUID id) {
        return queries.findById(id).orElseThrow(() -> new NotFound("Performance not found"));
    }
}
