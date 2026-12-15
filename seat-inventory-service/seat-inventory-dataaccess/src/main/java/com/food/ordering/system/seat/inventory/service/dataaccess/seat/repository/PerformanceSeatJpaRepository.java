package com.food.ordering.system.seat.inventory.service.dataaccess.seat.repository;

import com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity.PerformanceSeatEntity;
import com.food.ordering.system.seat.inventory.service.dataaccess.seat.entity.PerformanceSeatEntityId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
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
}
