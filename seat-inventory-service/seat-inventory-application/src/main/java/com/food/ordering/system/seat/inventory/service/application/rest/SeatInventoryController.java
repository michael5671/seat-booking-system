package com.food.ordering.system.seat.inventory.service.application.rest;

import com.food.ordering.system.seat.inventory.service.domain.dto.PerformanceView;
import com.food.ordering.system.seat.inventory.service.domain.ports.input.service.SeatInventoryApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/performances")
class SeatInventoryController {
    private final SeatInventoryApplicationService seatInventoryApplicationService;

    SeatInventoryController(SeatInventoryApplicationService seatInventoryApplicationService) {
        this.seatInventoryApplicationService = seatInventoryApplicationService;
    }

    @GetMapping("/{id}")
    PerformanceView find(@PathVariable UUID id) {
        try {
            return seatInventoryApplicationService.find(id);
        } catch (SeatInventoryApplicationService.NotFound failure) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, failure.getMessage(), failure);
        }
    }
}
