package com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record PerformanceSeatEntityId(UUID performanceId, String code) implements Serializable {}
