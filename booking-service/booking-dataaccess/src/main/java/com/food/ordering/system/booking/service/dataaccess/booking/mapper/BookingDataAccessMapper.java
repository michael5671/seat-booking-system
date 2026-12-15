package com.food.ordering.system.booking.service.dataaccess.booking.mapper;

import com.food.ordering.system.booking.service.dataaccess.booking.entity.BookingEntity;
import com.food.ordering.system.booking.service.domain.entity.Booking;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BookingDataAccessMapper {
    public Booking bookingEntityToBooking(BookingEntity entity) {
        return new Booking(entity.getId(), entity.getCustomerId(), entity.getPerformanceId(),
                List.of(entity.getSeatCodes().split(",")), entity.getAmountMinor(), entity.getCurrency(),
                entity.getStatus(), entity.getHoldExpiresAt(), entity.getReason());
    }
}
