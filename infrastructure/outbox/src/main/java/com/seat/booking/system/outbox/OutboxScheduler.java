package com.seat.booking.system.outbox;

public interface OutboxScheduler {
    void processOutboxMessage();
}
