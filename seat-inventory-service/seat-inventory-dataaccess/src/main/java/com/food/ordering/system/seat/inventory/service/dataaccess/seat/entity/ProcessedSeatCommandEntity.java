package com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@Entity
@Table(name = "processed_seat_command")
public class ProcessedSeatCommandEntity {
    @Id
    private UUID messageId;
}
