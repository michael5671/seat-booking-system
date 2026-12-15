package com.food.ordering.system.seat.inventory.service.dataaccess.seat.adapter;

import com.food.ordering.system.seat.inventory.service.dataaccess.performance.entity.PerformanceEntity;
import com.food.ordering.system.seat.inventory.service.dataaccess.performance.repository.PerformanceJpaRepository;
import com.food.ordering.system.seat.inventory.service.dataaccess.seat.mapper.SeatInventoryDataAccessMapper;
import com.food.ordering.system.seat.inventory.service.dataaccess.seat.repository.PerformanceSeatJpaRepository;
import com.food.ordering.system.seat.inventory.service.dataaccess.seat.repository.ProcessedSeatCommandJpaRepository;
import com.food.ordering.system.seat.inventory.service.dataaccess.seat.repository.SeatHoldJpaRepository;
import com.food.ordering.system.seat.inventory.service.domain.entity.PerformanceSeat;
import com.food.ordering.system.seat.inventory.service.domain.entity.SeatHold;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.repository.SeatInventoryRepository;
import com.food.ordering.system.seat.inventory.service.domain.valueobject.HoldState;
import com.food.ordering.system.seat.inventory.service.domain.valueobject.SeatState;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class SeatInventoryRepositoryImpl implements SeatInventoryRepository {
    private final PerformanceJpaRepository performances;
    private final PerformanceSeatJpaRepository seats;
    private final SeatHoldJpaRepository holds;
    private final ProcessedSeatCommandJpaRepository processedCommands;
    private final SeatInventoryDataAccessMapper mapper;

    SeatInventoryRepositoryImpl(PerformanceJpaRepository performances, PerformanceSeatJpaRepository seats,
                                SeatHoldJpaRepository holds, ProcessedSeatCommandJpaRepository processedCommands,
                                SeatInventoryDataAccessMapper mapper) {
        this.performances = performances;
        this.seats = seats;
        this.holds = holds;
        this.processedCommands = processedCommands;
        this.mapper = mapper;
    }

    @Override
    public boolean claimCommand(UUID messageId) {
        return processedCommands.insertIfAbsent(messageId) == 1;
    }

    @Override
    public Optional<String> currency(UUID performanceId) {
        return performances.findById(performanceId).map(PerformanceEntity::getCurrency);
    }

    @Override
    public boolean createHold(UUID bookingId, UUID performanceId, List<String> codes) {
        return holds.insertIfAbsent(bookingId, performanceId, String.join(",", codes)) == 1;
    }

    @Override
    public List<PerformanceSeat> lockSeats(UUID performanceId, List<String> codes) {
        return seats.findSeatsForUpdate(performanceId, codes).stream().map(mapper::seatEntityToSeat).toList();
    }

    @Override
    public OffsetDateTime now() {
        return Instant.EPOCH.plus(holds.currentDatabaseTimeInMicros(), ChronoUnit.MICROS).atOffset(ZoneOffset.UTC);
    }

    @Override
    public void activateHold(UUID bookingId, long amount, OffsetDateTime expiresAt) {
        holds.findById(bookingId).orElseThrow().activate(amount, expiresAt);
    }

    @Override
    public void assignSeats(UUID bookingId, UUID performanceId, List<String> codes) {
        var allocation = seats.findSeatsForUpdate(performanceId, codes);
        if (allocation.size() != codes.size()
                || allocation.stream().anyMatch(seat -> seat.getState() != SeatState.AVAILABLE)) {
            throw new IllegalStateException("Seat allocation changed during hold");
        }
        allocation.forEach(seat -> seat.holdFor(bookingId));
    }

    @Override
    public Optional<SeatHold> lockHold(UUID bookingId) {
        return holds.findByIdForUpdate(bookingId).map(mapper::holdEntityToHold);
    }

    @Override
    public List<SeatHold> lockExpiredHolds() {
        return holds.findExpiredForUpdate().stream().map(mapper::holdEntityToHold).toList();
    }

    @Override
    public void updateHold(UUID bookingId, HoldState state, String reason) {
        holds.findById(bookingId).orElseThrow().updateState(state, reason);
    }

    @Override
    public void updateHeldSeats(SeatHold hold, SeatState state) {
        var allocation = seats.findSeatsForUpdate(hold.performanceId(), hold.seats());
        if (allocation.size() != hold.seats().size()
                || allocation.stream().anyMatch(seat -> seat.getState() != SeatState.HELD
                    || !hold.bookingId().equals(seat.getBookingId()))) {
            throw new IllegalStateException("Seat allocation no longer matches its hold");
        }
        allocation.forEach(seat -> seat.updateAllocation(state));
    }
}
