package com.seat.booking.system.seat.inventory.service.dataaccess.seat.mapper;

import com.seat.booking.system.seat.inventory.service.dataaccess.seat.entity.PerformanceSeatEntity;
import com.seat.booking.system.seat.inventory.service.dataaccess.seat.entity.SeatHoldEntity;
import com.seat.booking.system.seat.inventory.service.domain.entity.PerformanceSeat;
import com.seat.booking.system.seat.inventory.service.domain.entity.SeatHold;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SeatInventoryDataAccessMapper {
    public PerformanceSeat seatEntityToSeat(PerformanceSeatEntity entity) {
        return new PerformanceSeat(entity.getId().code(), entity.getPriceMinor(), entity.getState());
    }

    public SeatHold holdEntityToHold(SeatHoldEntity entity) {
        return new SeatHold(entity.getBookingId(), entity.getPerformance().getId(),
                List.of(entity.getSeatCodes().split(",")), entity.getAmountMinor(), entity.getExpiresAt(),
                entity.getState(), entity.getPerformance().getCurrency());
    }
}
