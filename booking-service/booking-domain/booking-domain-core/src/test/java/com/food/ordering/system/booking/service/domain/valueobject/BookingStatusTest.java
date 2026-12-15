package com.food.ordering.system.booking.service.domain.valueobject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingStatusTest {
    @Test
    void movesToPendingPaymentOnlyAfterSeatsAreHeld() {
        assertEquals(BookingStatus.PENDING_PAYMENT, BookingStatus.PENDING_HOLD.after(SeatHoldOutcome.HELD));
        assertEquals(BookingStatus.PENDING_PAYMENT, BookingStatus.PENDING_PAYMENT.after(SeatHoldOutcome.HELD));
    }

    @Test
    void recordsRejectionWithoutReopeningTheBooking() {
        assertEquals(BookingStatus.HOLD_REJECTED, BookingStatus.PENDING_HOLD.after(SeatHoldOutcome.REJECTED));
        assertEquals(BookingStatus.HOLD_REJECTED, BookingStatus.HOLD_REJECTED.after(SeatHoldOutcome.HELD));
    }

    @Test
    void handlesExpiryBeforeOrAfterTheHoldResult() {
        assertEquals(BookingStatus.HOLD_EXPIRED, BookingStatus.PENDING_HOLD.after(SeatHoldOutcome.EXPIRED));
        assertEquals(BookingStatus.HOLD_EXPIRED, BookingStatus.PENDING_PAYMENT.after(SeatHoldOutcome.EXPIRED));
        assertEquals(BookingStatus.HOLD_EXPIRED, BookingStatus.HOLD_EXPIRED.after(SeatHoldOutcome.HELD));
    }
}
