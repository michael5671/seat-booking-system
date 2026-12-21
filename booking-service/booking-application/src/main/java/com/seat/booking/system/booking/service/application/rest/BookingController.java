package com.seat.booking.system.booking.service.application.rest;

import com.seat.booking.system.booking.service.domain.entity.Booking;
import com.seat.booking.system.booking.service.domain.entity.Ticket;
import com.seat.booking.system.booking.service.domain.ports.input.service.BookingApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/bookings")
class BookingController {
    private final BookingApplicationService bookings;

    BookingController(BookingApplicationService bookings) {
        this.bookings = bookings;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    Booking create(@RequestHeader("Idempotency-Key") UUID id, @Valid @RequestBody CreateBookingCommand request) {
        try {
            return bookings.create(id, request.customerId(), request.performanceId(), request.seats(),
                    request.amountMinor(), request.currency());
        } catch (IllegalArgumentException failure) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, failure.getMessage(), failure);
        } catch (BookingApplicationService.Conflict failure) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, failure.getMessage(), failure);
        }
    }

    @GetMapping("/{id}")
    Booking find(@PathVariable UUID id, @RequestParam UUID customerId) {
        try {
            return bookings.find(id, customerId);
        } catch (BookingApplicationService.NotFound failure) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, failure.getMessage(), failure);
        }
    }

    @GetMapping("/{id}/tickets")
    List<Ticket> tickets(@PathVariable UUID id, @RequestParam UUID customerId) {
        try {
            return bookings.tickets(id, customerId);
        } catch (BookingApplicationService.NotFound failure) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, failure.getMessage(), failure);
        }
    }

    record CreateBookingCommand(@NotNull UUID customerId, @NotNull UUID performanceId,
                         @NotNull List<String> seats, @NotNull @Positive Long amountMinor,
                         @NotBlank String currency) {}
}
