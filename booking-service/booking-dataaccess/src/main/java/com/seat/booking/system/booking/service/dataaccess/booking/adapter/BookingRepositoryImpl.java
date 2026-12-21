package com.seat.booking.system.booking.service.dataaccess.booking.adapter;

import com.seat.booking.system.booking.service.dataaccess.booking.mapper.BookingDataAccessMapper;
import com.seat.booking.system.booking.service.dataaccess.booking.repository.BookingJpaRepository;
import com.seat.booking.system.booking.service.domain.entity.Booking;
import com.seat.booking.system.booking.service.domain.ports.output.repository.BookingRepository;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

@Slf4j
@Repository
class BookingRepositoryImpl implements BookingRepository {
    private final BookingJpaRepository repository;
    private final BookingDataAccessMapper mapper;

    private final Cache<StatusKey, Booking> statuses;
    private final boolean cacheEnabled;
    private final AtomicLong statusRevision = new AtomicLong();
    private final LongAdder cacheHits = new LongAdder();
    private final LongAdder cacheMisses = new LongAdder();
    private final AtomicLong cacheLookups = new AtomicLong();

    private record StatusKey(UUID bookingId, UUID customerId) {}

    BookingRepositoryImpl(BookingJpaRepository repository, BookingDataAccessMapper mapper,
                          @Value("${ticket.booking.status-cache.enabled:false}") boolean cacheEnabled) {
        this.cacheEnabled = cacheEnabled;
        statuses = Caffeine.newBuilder().maximumSize(10_000).expireAfterWrite(Duration.ofSeconds(1))
                .build();
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public boolean insertIfAbsent(Booking booking) {
        return repository.insertIfAbsent(booking.id(), booking.customerId(), booking.performanceId(),
                String.join(",", booking.seats()), booking.amountMinor(), booking.currency(), booking.status().name()) == 1;
    }

    @Override
    public Optional<Booking> lock(UUID id) {
        return repository.findByIdForUpdate(id).map(mapper::bookingEntityToBooking);
    }

    @Override
    public Optional<Booking> find(UUID id, UUID customerId) {
        if (!cacheEnabled) {
            return repository.findByIdAndCustomerId(id, customerId).map(mapper::bookingEntityToBooking);
        }
        var key = new StatusKey(id, customerId);
        var booking = statuses.getIfPresent(key);
        if (booking == null) {
            cacheMisses.increment();
            long revision = statusRevision.get();
            var loaded = repository.findByIdAndCustomerId(id, customerId)
                    .map(mapper::bookingEntityToBooking).orElse(null);
            if (loaded != null) {
                statuses.asMap().computeIfAbsent(key, ignored ->
                        statusRevision.get() == revision ? loaded : null);
            }
            booking = loaded;
        } else {
            cacheHits.increment();
        }
        if (cacheLookups.incrementAndGet() % 1000 == 0) {
            log.info("Booking status cache hits={} misses={}", cacheHits.sum(), cacheMisses.sum());
        }
        return Optional.ofNullable(booking);
    }

    @Override
    public void updateState(Booking booking) {
        var entity = repository.findById(booking.id()).orElseThrow();
        entity.updateState(booking.status(), booking.holdExpiresAt(), booking.reason());
        if (cacheEnabled) {
            var key = new StatusKey(booking.id(), booking.customerId());
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    statusRevision.incrementAndGet();
                    statuses.invalidate(key);
                }
            });
        }
    }
}
