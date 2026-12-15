package com.food.ordering.system.booking.service.domain;

import com.food.ordering.system.domain.valueobject.SeatSelection;
import com.food.ordering.system.booking.service.domain.entity.Booking;
import com.food.ordering.system.booking.service.domain.valueobject.SeatHoldOutcome;
import com.food.ordering.system.booking.service.domain.ports.input.service.BookingApplicationService;
import com.food.ordering.system.booking.service.domain.ports.input.message.listener.SeatHoldResponseMessageListener;
import com.food.ordering.system.booking.service.domain.ports.output.repository.BookingRepository;
import com.food.ordering.system.booking.service.domain.outbox.model.SeatHoldRequestEventPayload;
import com.food.ordering.system.booking.service.domain.outbox.scheduler.SeatHoldRequestOutboxHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
class BookingApplicationServiceImpl implements BookingApplicationService, SeatHoldResponseMessageListener {
    private final BookingRepository bookings;
    private final SeatHoldRequestOutboxHelper outbox;

    BookingApplicationServiceImpl(BookingRepository bookings, SeatHoldRequestOutboxHelper outbox) {
        this.bookings = bookings;
        this.outbox = outbox;
    }

    @Override
    @Transactional
    public Booking create(UUID id, UUID customerId, UUID performanceId, List<String> requestedSeats,
                          long amountMinor, String requestedCurrency) {
        var seats = SeatSelection.normalize(requestedSeats);
        var currency = SeatSelection.currency(requestedCurrency);
        var pending = Booking.pending(id, customerId, performanceId, seats, amountMinor, currency);
        if (bookings.insertIfAbsent(pending)) {
            outbox.saveSeatHoldRequestOutboxMessage(new SeatHoldRequestEventPayload(UUID.randomUUID(), id, performanceId, seats, amountMinor, currency));
            return pending;
        }

        var existing = bookings.lock(id).orElseThrow();
        if (!existing.matches(customerId, performanceId, seats, amountMinor, currency)) {
            throw new Conflict("Idempotency key is already in use");
        }
        return existing;
    }

    @Override
    @Transactional(readOnly = true)
    public Booking find(UUID id, UUID customerId) {
        return bookings.find(id, customerId).orElseThrow(() -> new NotFound("Booking not found"));
    }

    @Override
    @Transactional
    public void applySeatResult(Result result) {
        var candidate = bookings.lock(result.bookingId());
        if (candidate.isEmpty()) {
            return;
        }
        Booking booking = candidate.get();
        if (!booking.performanceId().equals(result.performanceId()) || !booking.seats().equals(result.seats())) {
            throw new IllegalArgumentException("Seat hold result does not match booking " + booking.id());
        }
        if (result.outcome() == SeatHoldOutcome.HELD
                && (booking.amountMinor() != result.amountMinor() || !booking.currency().equals(result.currency())
                || result.expiresAt() == null)) {
            throw new IllegalArgumentException("Seat hold confirmation has invalid terms for booking " + booking.id());
        }
        var updated = booking.apply(result.outcome(), result.expiresAt(), result.reason());
        if (updated != booking) {
            bookings.updateState(updated);
        }
    }
}
