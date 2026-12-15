package com.food.ordering.system.seat.inventory.service.domain.ports.input.service;

import com.food.ordering.system.seat.inventory.service.domain.dto.PerformanceView;

import java.util.UUID;

public interface SeatInventoryApplicationService {
    PerformanceView find(UUID id);

    class NotFound extends RuntimeException {
        public NotFound(String message) {
            super(message);
        }
    }
}
