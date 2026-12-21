package com.seat.booking.system.booking.service.domain;

import com.seat.booking.system.booking.service.domain.entity.Booking;
import com.seat.booking.system.booking.service.domain.entity.Ticket;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestEventPayload;
import com.seat.booking.system.booking.service.domain.outbox.scheduler.PaymentRequestOutboxHelper;
import com.seat.booking.system.booking.service.domain.ports.input.message.listener.SeatHoldResponseMessageListener;
import com.seat.booking.system.booking.service.domain.ports.output.repository.BookingRepository;
import com.seat.booking.system.booking.service.domain.ports.output.repository.TicketRepository;
import com.seat.booking.system.booking.service.domain.valueobject.BookingStatus;
import com.seat.booking.system.booking.service.domain.valueobject.SeatHoldOutcome;
import com.seat.booking.system.saga.SagaStep;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class BookingSeatSaga implements SagaStep<SeatHoldResponseMessageListener.Result> {
    private final BookingRepository bookings;
    private final TicketRepository tickets;
    private final PaymentRequestOutboxHelper paymentOutbox;

    public BookingSeatSaga(BookingRepository bookings, TicketRepository tickets,
                           PaymentRequestOutboxHelper paymentOutbox) {
        this.bookings = bookings;
        this.tickets = tickets;
        this.paymentOutbox = paymentOutbox;
    }

    @Override
    @Transactional
    public void process(SeatHoldResponseMessageListener.Result result) {
        apply(result);
    }

    @Override
    @Transactional
    public void rollback(SeatHoldResponseMessageListener.Result result) {
        apply(result);
    }

    private void apply(SeatHoldResponseMessageListener.Result result) {
        var candidate = bookings.lock(result.bookingId());
        if (candidate.isEmpty()) {
            return;
        }
        Booking booking = candidate.get();
        if (!booking.performanceId().equals(result.performanceId()) || !booking.seats().equals(result.seats())) {
            throw new IllegalArgumentException("Seat result does not match booking " + booking.id());
        }
        if ((result.outcome() == SeatHoldOutcome.HELD || result.outcome() == SeatHoldOutcome.CONFIRMED)
                && (booking.amountMinor() != result.amountMinor() || !booking.currency().equals(result.currency())
                || result.expiresAt() == null)) {
            throw new IllegalArgumentException("Seat result has invalid terms for booking " + booking.id());
        }
        Booking updated = booking.apply(result.outcome(), result.expiresAt(), result.reason());
        if (updated == booking) {
            return;
        }
        bookings.updateState(updated);
        if (updated.status() == BookingStatus.PENDING_PAYMENT) {
            savePaymentCommand(updated, PaymentRequestEventPayload.Action.PENDING);
        } else if (updated.status() == BookingStatus.CONFIRMED) {
            tickets.issue(Ticket.issueFor(updated));
        } else if (updated.status() == BookingStatus.REFUND_PENDING) {
            savePaymentCommand(updated, PaymentRequestEventPayload.Action.CANCELLED);
        }
    }

    private void savePaymentCommand(Booking booking, PaymentRequestEventPayload.Action action) {
        paymentOutbox.savePaymentRequestOutboxMessage(new PaymentRequestEventPayload(UUID.randomUUID(),
                booking.id(), booking.customerId(), booking.amountMinor(), booking.currency(), action,
                System.currentTimeMillis()));
    }
}
