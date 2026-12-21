package com.seat.booking.system.booking.service.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seat.booking.system.booking.service.domain.entity.Booking;
import com.seat.booking.system.booking.service.domain.entity.Ticket;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestOutboxMessage;
import com.seat.booking.system.booking.service.domain.outbox.scheduler.PaymentRequestOutboxHelper;
import com.seat.booking.system.booking.service.domain.outbox.scheduler.SeatHoldRequestOutboxHelper;
import com.seat.booking.system.booking.service.domain.ports.input.message.listener.PaymentResponseMessageListener;
import com.seat.booking.system.booking.service.domain.ports.input.message.listener.SeatHoldResponseMessageListener;
import com.seat.booking.system.booking.service.domain.ports.output.repository.BookingRepository;
import com.seat.booking.system.booking.service.domain.ports.output.repository.PaymentRequestOutboxRepository;
import com.seat.booking.system.booking.service.domain.ports.output.repository.SeatHoldRequestOutboxRepository;
import com.seat.booking.system.booking.service.domain.ports.output.repository.TicketRepository;
import com.seat.booking.system.booking.service.domain.valueobject.BookingStatus;
import com.seat.booking.system.booking.service.domain.valueobject.SeatHoldOutcome;
import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.outbox.OutboxStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BookingSagaTest {
    private final UUID id = UUID.randomUUID();
    private final UUID customer = UUID.randomUUID();
    private final UUID performance = UUID.randomUUID();
    private final OffsetDateTime expiry = OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10);
    private final MemoryBookings bookings = new MemoryBookings();
    private final MemoryTickets tickets = new MemoryTickets();
    private final MemoryPayments paymentMessages = new MemoryPayments();
    private final MemorySeatCommands seatMessages = new MemorySeatCommands();
    private BookingPaymentSaga paymentSaga;
    private BookingSeatSaga seatSaga;

    @BeforeEach
    void setUp() {
        bookings.current = Booking.pending(id, customer, performance, List.of("A12", "A13"), 10000, "USD")
                .apply(SeatHoldOutcome.HELD, expiry, null);
        var mapper = new ObjectMapper();
        var paymentOutbox = new PaymentRequestOutboxHelper(paymentMessages, mapper);
        paymentSaga = new BookingPaymentSaga(bookings, new SeatHoldRequestOutboxHelper(seatMessages, mapper), paymentOutbox);
        seatSaga = new BookingSeatSaga(bookings, tickets, paymentOutbox);
    }

    @Test
    void issuesOneTicketPerSeatOnlyAfterPaymentAndConfirmation() {
        paymentSaga.process(payment(PaymentStatus.COMPLETED, null));
        assertEquals(BookingStatus.CONFIRMING_SEATS, bookings.current.status());
        assertEquals(0, tickets.saved.size());
        assertEquals(1, seatMessages.saved.size());
        assertTrue(seatMessages.saved.getFirst().payload().contains("CONFIRM"));

        seatSaga.process(seat(SeatHoldOutcome.CONFIRMED));
        seatSaga.process(seat(SeatHoldOutcome.CONFIRMED));
        paymentSaga.process(payment(PaymentStatus.COMPLETED, null));
        assertEquals(BookingStatus.CONFIRMED, bookings.current.status());
        assertEquals(List.of("A12", "A13"), tickets.saved.stream().map(Ticket::seatCode).toList());
        assertEquals(1, seatMessages.saved.size());
    }

    @Test
    void refundsLatePaymentAfterHoldExpired() {
        bookings.current = bookings.current.apply(SeatHoldOutcome.EXPIRED, expiry, null);
        paymentSaga.process(payment(PaymentStatus.COMPLETED, null));
        assertEquals(BookingStatus.REFUND_PENDING, bookings.current.status());
        assertEquals(0, seatMessages.saved.size());
        assertEquals(1, paymentMessages.saved.size());
        assertTrue(paymentMessages.saved.getFirst().payload().contains("CANCELLED"));

        paymentSaga.rollback(payment(PaymentStatus.CANCELLED, null));
        assertEquals(BookingStatus.REFUNDED, bookings.current.status());
        assertTrue(tickets.saved.isEmpty());
    }

    @Test
    void releasesHoldAfterPaymentFailure() {
        paymentSaga.rollback(payment(PaymentStatus.FAILED, "insufficient credit"));
        assertEquals(BookingStatus.RELEASING_SEATS, bookings.current.status());
        assertTrue(seatMessages.saved.getFirst().payload().contains("RELEASE"));
        seatSaga.rollback(seat(SeatHoldOutcome.RELEASED));
        assertEquals(BookingStatus.PAYMENT_FAILED, bookings.current.status());
        assertEquals("insufficient credit", bookings.current.reason());
        assertTrue(tickets.saved.isEmpty());
    }

    private PaymentResponseMessageListener.Result payment(PaymentStatus status, String reason) {
        return new PaymentResponseMessageListener.Result(id, id, customer, new BigDecimal("100.00"), status, reason);
    }

    private SeatHoldResponseMessageListener.Result seat(SeatHoldOutcome outcome) {
        return new SeatHoldResponseMessageListener.Result(id, performance, List.of("A12", "A13"),
                10000, "USD", outcome, expiry, null);
    }

    private static final class MemoryBookings implements BookingRepository {
        Booking current;
        public boolean insertIfAbsent(Booking booking) { throw new UnsupportedOperationException(); }
        public Optional<Booking> find(UUID id, UUID customerId) { return Optional.of(current); }
        public Optional<Booking> lock(UUID id) { return Optional.of(current); }
        public void updateState(Booking booking) { current = booking; }
    }

    private static final class MemoryTickets implements TicketRepository {
        final List<Ticket> saved = new ArrayList<>();
        public void issue(List<Ticket> tickets) { saved.addAll(tickets); }
        public List<Ticket> findByBookingId(UUID bookingId) { return List.copyOf(saved); }
    }

    private static final class MemoryPayments implements PaymentRequestOutboxRepository {
        final List<PaymentRequestOutboxMessage> saved = new ArrayList<>();
        public void save(PaymentRequestOutboxMessage message) { saved.add(message); }
        public List<PaymentRequestOutboxMessage> findBatchByOutboxStatus(OutboxStatus status) { return List.copyOf(saved); }
        public int deleteByOutboxStatus(OutboxStatus status) { return 0; }
    }

    private static final class MemorySeatCommands implements SeatHoldRequestOutboxRepository {
        final List<SeatHoldRequestOutboxMessage> saved = new ArrayList<>();
        public void save(SeatHoldRequestOutboxMessage message) { saved.add(message); }
        public List<SeatHoldRequestOutboxMessage> findBatchByOutboxStatus(OutboxStatus status) { return List.copyOf(saved); }
        public int deleteByOutboxStatus(OutboxStatus status) { return 0; }
    }
}
