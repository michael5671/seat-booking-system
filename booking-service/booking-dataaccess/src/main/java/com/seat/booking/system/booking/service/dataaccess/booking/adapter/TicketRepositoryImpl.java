package com.seat.booking.system.booking.service.dataaccess.booking.adapter;

import com.seat.booking.system.booking.service.dataaccess.booking.mapper.TicketDataAccessMapper;
import com.seat.booking.system.booking.service.dataaccess.booking.repository.TicketJpaRepository;
import com.seat.booking.system.booking.service.domain.entity.Ticket;
import com.seat.booking.system.booking.service.domain.ports.output.repository.TicketRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class TicketRepositoryImpl implements TicketRepository {
    private final TicketJpaRepository repository;
    private final TicketDataAccessMapper mapper;

    public TicketRepositoryImpl(TicketJpaRepository repository, TicketDataAccessMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void issue(List<Ticket> tickets) {
        repository.saveAll(tickets.stream().map(mapper::toEntity).toList());
    }

    @Override
    public List<Ticket> findByBookingId(UUID bookingId) {
        return repository.findByBookingIdOrderBySeatCodeAsc(bookingId).stream().map(mapper::toDomain).toList();
    }
}
