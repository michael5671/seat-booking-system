package com.food.ordering.system.booking.service.dataaccess.booking.adapter;

import com.food.ordering.system.booking.service.dataaccess.booking.mapper.BookingDataAccessMapper;
import com.food.ordering.system.booking.service.dataaccess.booking.repository.BookingJpaRepository;
import com.food.ordering.system.booking.service.domain.entity.Booking;
import com.food.ordering.system.booking.service.domain.ports.output.repository.BookingRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class BookingRepositoryImpl implements BookingRepository {
    private final BookingJpaRepository repository;
    private final BookingDataAccessMapper mapper;

    BookingRepositoryImpl(BookingJpaRepository repository, BookingDataAccessMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public boolean insertIfAbsent(Booking booking) {
        return repository.insertIfAbsent(booking.id(), booking.customerId(), booking.performanceId(),
                String.join(",", booking.seats()), booking.amountMinor(), booking.currency(), booking.status().name()) == 1;
    }

    @Override
    public Optional<Booking> lock(UUID id) {
        return repository.findByIdForUpdate(id).map(mapper::bookingEntityToBooking);
    }

    @Override
    public Optional<Booking> find(UUID id, UUID customerId) {
        return repository.findByIdAndCustomerId(id, customerId).map(mapper::bookingEntityToBooking);
    }

    @Override
    public void updateState(Booking booking) {
        var entity = repository.findById(booking.id()).orElseThrow();
        entity.updateState(booking.status(), booking.holdExpiresAt(), booking.reason());
    }
}
