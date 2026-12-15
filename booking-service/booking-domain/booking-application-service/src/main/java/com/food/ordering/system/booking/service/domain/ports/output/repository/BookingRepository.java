package com.food.ordering.system.booking.service.domain.ports.output.repository;

import com.food.ordering.system.booking.service.domain.entity.Booking;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository {
    boolean insertIfAbsent(Booking booking);
    Optional<Booking> find(UUID id, UUID customerId);
    Optional<Booking> lock(UUID id);
    void updateState(Booking booking);
}
