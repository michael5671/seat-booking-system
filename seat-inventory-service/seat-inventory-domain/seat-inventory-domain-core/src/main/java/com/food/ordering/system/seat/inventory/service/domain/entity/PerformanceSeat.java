package com.food.ordering.system.seat.inventory.service.domain.entity;

import com.food.ordering.system.seat.inventory.service.domain.valueobject.SeatState;

public record PerformanceSeat(String code, long priceMinor, SeatState state) {}
