package com.seat.booking.system.booking.service.domain;

import com.seat.booking.system.booking.service.domain.entity.Booking;
import com.seat.booking.system.booking.service.domain.outbox.model.PaymentRequestEventPayload;
import com.seat.booking.system.booking.service.domain.outbox.model.SeatHoldRequestEventPayload;
import com.seat.booking.system.booking.service.domain.outbox.scheduler.PaymentRequestOutboxHelper;
import com.seat.booking.system.booking.service.domain.outbox.scheduler.SeatHoldRequestOutboxHelper;
import com.seat.booking.system.booking.service.domain.ports.input.message.listener.PaymentResponseMessageListener;
import com.seat.booking.system.booking.service.domain.ports.output.repository.BookingRepository;
import com.seat.booking.system.booking.service.domain.valueobject.BookingStatus;
import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.saga.SagaStep;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class BookingPaymentSaga implements SagaStep<PaymentResponseMessageListener.Result> {
    private final BookingRepository bookings;
    private final SeatHoldRequestOutboxHelper seatOutbox;
    private final PaymentRequestOutboxHelper paymentOutbox;

    public BookingPaymentSaga(BookingRepository bookings, SeatHoldRequestOutboxHelper seatOutbox,
                              PaymentRequestOutboxHelper paymentOutbox) {
        this.bookings = bookings;
        this.seatOutbox = seatOutbox;
        this.paymentOutbox = paymentOutbox;
    }

    @Override
    @Transactional
    public void process(PaymentResponseMessageListener.Result result) {
        apply(result);
    }

    @Override
    @Transactional
    public void rollback(PaymentResponseMessageListener.Result result) {
        apply(result);
    }

    private void apply(PaymentResponseMessageListener.Result result) {
        var candidate = bookings.lock(result.bookingId());
        if (candidate.isEmpty()) {
            return;
        }
        Booking booking = candidate.get();
        if (!result.sagaId().equals(booking.id()) || !result.customerId().equals(booking.customerId())
                || result.price().compareTo(BigDecimal.valueOf(booking.amountMinor(), 2)) != 0) {
            throw new IllegalArgumentException("Payment result does not match booking " + booking.id());
        }
        Booking updated = booking.apply(result.status(), result.reason());
        if (updated == booking) {
            return;
        }
        bookings.updateState(updated);
        if (updated.status() == BookingStatus.CONFIRMING_SEATS) {
            saveSeatCommand(updated, SeatHoldRequestEventPayload.Action.CONFIRM);
        } else if (updated.status() == BookingStatus.RELEASING_SEATS) {
            saveSeatCommand(updated, SeatHoldRequestEventPayload.Action.RELEASE);
        } else if (updated.status() == BookingStatus.REFUND_PENDING) {
            paymentOutbox.savePaymentRequestOutboxMessage(new PaymentRequestEventPayload(UUID.randomUUID(),
                    updated.id(), updated.customerId(), updated.amountMinor(), updated.currency(),
                    PaymentRequestEventPayload.Action.CANCELLED, System.currentTimeMillis()));
        }
    }

    private void saveSeatCommand(Booking booking, SeatHoldRequestEventPayload.Action action) {
        seatOutbox.saveSeatHoldRequestOutboxMessage(new SeatHoldRequestEventPayload(UUID.randomUUID(), booking.id(),
                booking.performanceId(), booking.seats(), booking.amountMinor(), booking.currency(), action));
    }
}
