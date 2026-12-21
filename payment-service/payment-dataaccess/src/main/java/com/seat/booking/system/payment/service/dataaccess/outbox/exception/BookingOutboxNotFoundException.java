package com.seat.booking.system.payment.service.dataaccess.outbox.exception;

public class BookingOutboxNotFoundException extends RuntimeException {

    public BookingOutboxNotFoundException(String message) {
        super(message);
    }
}
