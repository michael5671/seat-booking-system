package com.food.ordering.system.seat.inventory.service.dataaccess.performance.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Immutable
@Table(name = "performance")
public class PerformanceEntity {
    @Id
    private UUID id;
    private String currency;
}
