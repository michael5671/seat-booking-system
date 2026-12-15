package com.food.ordering.system.seat.inventory.service.domain.ports.output.repository;

import com.food.ordering.system.seat.inventory.service.domain.valueobject.HoldState;
import com.food.ordering.system.seat.inventory.service.domain.entity.PerformanceSeat;
import com.food.ordering.system.seat.inventory.service.domain.entity.SeatHold;
import com.food.ordering.system.seat.inventory.service.domain.valueobject.SeatState;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SeatInventoryRepository {
    boolean claimCommand(UUID messageId);
    Optional<String> currency(UUID performanceId);
    boolean createHold(UUID bookingId, UUID performanceId, List<String> seats);
    List<PerformanceSeat> lockSeats(UUID performanceId, List<String> seats);
    OffsetDateTime now();
    void activateHold(UUID bookingId, long amount, OffsetDateTime expiresAt);
    void assignSeats(UUID bookingId, UUID performanceId, List<String> seats);
    Optional<SeatHold> lockHold(UUID bookingId);
    List<SeatHold> lockExpiredHolds();
    void updateHold(UUID bookingId, HoldState state, String reason);
    void updateHeldSeats(SeatHold hold, SeatState state);
}
