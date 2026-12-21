package com.seat.booking.system.outbox;

public record OutboxDispatchResult(int selected, int acknowledged) {}
