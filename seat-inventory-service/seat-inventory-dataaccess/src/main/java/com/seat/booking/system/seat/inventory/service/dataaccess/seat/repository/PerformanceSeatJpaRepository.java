package com.seat.booking.system.seat.inventory.service.dataaccess.seat.repository;

import com.seat.booking.system.seat.inventory.service.dataaccess.seat.entity.PerformanceSeatEntity;
import com.seat.booking.system.seat.inventory.service.dataaccess.seat.entity.PerformanceSeatEntityId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PerformanceSeatJpaRepository extends Repository<PerformanceSeatEntity, PerformanceSeatEntityId> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select seat from PerformanceSeatEntity seat
            where seat.id.performanceId = :performanceId and seat.id.code in :codes
            order by seat.id.code
            """)
    List<PerformanceSeatEntity> findSeatsForUpdate(@Param("performanceId") UUID performanceId,
                                                  @Param("codes") List<String> codes);

    @Modifying
    @Query("""
            update PerformanceSeatEntity seat
            set seat.state = com.seat.booking.system.seat.inventory.service.domain.valueobject.SeatState.HELD,
                seat.bookingId = :bookingId
            where seat.id.performanceId = :performanceId and seat.id.code in :codes
                and seat.state = com.seat.booking.system.seat.inventory.service.domain.valueobject.SeatState.AVAILABLE
            """)
    int assignAvailableSeats(@Param("bookingId") UUID bookingId, @Param("performanceId") UUID performanceId,
                             @Param("codes") List<String> codes);
}
