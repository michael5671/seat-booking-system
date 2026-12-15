package com.food.ordering.system.seat.inventory.service.dataaccess.performance.mapper;

import com.food.ordering.system.seat.inventory.service.dataaccess.performance.entity.PerformanceCatalogViewEntity;
import com.food.ordering.system.seat.inventory.service.domain.dto.PerformanceView;
import com.food.ordering.system.seat.inventory.service.domain.dto.PerformanceView.SeatView;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PerformanceCatalogDataAccessMapper {
    public PerformanceView catalogRowsToPerformanceView(List<PerformanceCatalogViewEntity> rows) {
        var performance = rows.getFirst();
        var seats = rows.stream()
                .filter(row -> row.getSeatCode() != null)
                .map(row -> new SeatView(row.getSeatCode(), row.getSeatPriceMinor(), row.getState()))
                .toList();
        return new PerformanceView(performance.getPerformanceId(), performance.getEventId(),
                performance.getEventTitle(), performance.getStartsAt(), performance.getCurrency(), seats);
    }
}
