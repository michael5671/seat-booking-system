package com.seat.booking.system.seat.inventory.service.domain.entity;

import com.seat.booking.system.seat.inventory.service.domain.valueobject.SeatState;

public record PerformanceSeat(String code, long priceMinor, SeatState state) {}
