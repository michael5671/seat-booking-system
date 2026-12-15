package com.food.ordering.system.booking.service.domain.outbox.model;

import java.util.List;
import java.util.UUID;

public record SeatHoldRequestEventPayload(UUID messageId, UUID bookingId, UUID performanceId, List<String> seats,
                          long amountMinor, String currency) {}
