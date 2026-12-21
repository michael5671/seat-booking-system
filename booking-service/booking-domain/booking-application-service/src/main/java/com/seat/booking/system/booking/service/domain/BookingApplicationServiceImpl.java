package com.seat.booking.system.booking.service.domain;

import com.seat.booking.system.domain.valueobject.SeatSelection;
import com.seat.booking.system.booking.service.domain.entity.Booking;
import com.seat.booking.system.booking.service.domain.entity.Ticket;
import com.seat.booking.system.booking.service.domain.ports.input.service.BookingApplicationService;
import com.seat.booking.system.booking.service.domain.ports.input.message.listener.SeatHoldResponseMessageListener;
import com.seat.booking.system.booking.service.domain.ports.input.message.listener.PaymentResponseMessageListener;
import com.seat.booking.system.booking.service.domain.ports.output.repository.BookingRepository;
import com.seat.booking.system.booking.service.domain.ports.output.repository.TicketRepository;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestEventPayload;
import com.seat.booking.system.booking.service.domain.outbox.scheduler.SeatHoldRequestOutboxHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
class BookingApplicationServiceImpl implements BookingApplicationService, SeatHoldResponseMessageListener,
        PaymentResponseMessageListener {
    private final BookingRepository bookings;
    private final SeatHoldRequestOutboxHelper outbox;
    private final TicketRepository tickets;
    private final BookingSeatSaga seatSaga;
    private final BookingPaymentSaga paymentSaga;

    BookingApplicationServiceImpl(BookingRepository bookings, SeatHoldRequestOutboxHelper outbox,
                                  TicketRepository tickets, BookingSeatSaga seatSaga, BookingPaymentSaga paymentSaga) {
        this.bookings = bookings;
        this.outbox = outbox;
        this.tickets = tickets;
        this.seatSaga = seatSaga;
        this.paymentSaga = paymentSaga;
    }

    @Override
    @Transactional
    public Booking create(UUID id, UUID customerId, UUID performanceId, List<String> requestedSeats,
                          long amountMinor, String requestedCurrency) {
        var seats = SeatSelection.normalize(requestedSeats);
        var currency = SeatSelection.currency(requestedCurrency);
        if (!"USD".equals(currency)) {
            throw new IllegalArgumentException("Credit payments support USD only");
        }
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
    public Booking find(UUID id, UUID customerId) {
        return bookings.find(id, customerId).orElseThrow(() -> new NotFound("Booking not found"));
    }

    @Override
    public List<Ticket> tickets(UUID id, UUID customerId) {
        find(id, customerId);
        return tickets.findByBookingId(id);
    }

    @Override
    public void applySeatResult(SeatHoldResponseMessageListener.Result result) {
        switch (result.outcome()) {
            case HELD, CONFIRMED -> seatSaga.process(result);
            default -> seatSaga.rollback(result);
        }
    }

    @Override
    public void applyPaymentResult(PaymentResponseMessageListener.Result result) {
        if (result.status() == com.seat.booking.system.domain.valueobject.PaymentStatus.COMPLETED) {
            paymentSaga.process(result);
        } else {
            paymentSaga.rollback(result);
        }
    }
}
