package com.food.ordering.system.booking.service.domain.ports.input.service;

import com.food.ordering.system.booking.service.domain.entity.Booking;
import java.util.List;
import java.util.UUID;

public interface BookingApplicationService {
    Booking create(UUID id, UUID customerId, UUID performanceId, List<String> seats, long amountMinor, String currency);
    Booking find(UUID id, UUID customerId);

    class Conflict extends RuntimeException {
        public Conflict(String message) { super(message); }
    }

    class NotFound extends RuntimeException {
        public NotFound(String message) { super(message); }
    }
}
