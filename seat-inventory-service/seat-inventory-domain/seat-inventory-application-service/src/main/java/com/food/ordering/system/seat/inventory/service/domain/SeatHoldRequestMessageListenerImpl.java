package com.food.ordering.system.seat.inventory.service.domain;

import com.food.ordering.system.domain.valueobject.SeatSelection;
import com.food.ordering.system.seat.inventory.service.domain.valueobject.HoldState;
import com.food.ordering.system.seat.inventory.service.domain.entity.SeatHold;
import com.food.ordering.system.seat.inventory.service.domain.valueobject.SeatState;
import com.food.ordering.system.seat.inventory.service.domain.ports.input.message.listener.SeatHoldRequestMessageListener;
import com.food.ordering.system.seat.inventory.service.domain.ports.output.repository.SeatInventoryRepository;
import com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseEventPayload;
import com.food.ordering.system.seat.inventory.service.domain.outbox.scheduler.SeatHoldResponseOutboxHelper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static com.food.ordering.system.seat.inventory.service.domain.outbox.model.SeatHoldResponseEventPayload.Outcome.*;

@Service
public class SeatHoldRequestMessageListenerImpl implements SeatHoldRequestMessageListener {
    private final SeatInventoryRepository repository;
    private final SeatHoldResponseOutboxHelper outbox;
    private final long holdSeconds;

    public SeatHoldRequestMessageListenerImpl(SeatInventoryRepository repository, SeatHoldResponseOutboxHelper outbox,
                                @Value("${ticket.hold-seconds:600}") long holdSeconds) {
        if (holdSeconds <= 0) {
            throw new IllegalArgumentException("Hold duration must be positive");
        }
        this.repository = repository;
        this.outbox = outbox;
        this.holdSeconds = holdSeconds;
    }

    @Override
    @Transactional
    public void receive(Command command) {
        var seats = SeatSelection.normalize(command.seats());
        if (!repository.claimCommand(command.messageId())) {
            return;
        }
        switch (command.action()) {
            case HOLD -> hold(command, seats);
            case CONFIRM, RELEASE -> updateHold(command, seats);
        }
    }

    private void hold(Command command, List<String> seats) {
        var currency = repository.currency(command.performanceId());
        if (currency.isEmpty()) {
            publish(command, seats, REJECTED, 0, command.currency(), null, "PERFORMANCE_NOT_FOUND");
            return;
        }
        if (!repository.createHold(command.bookingId(), command.performanceId(), seats)) {
            return;
        }
        var locked = repository.lockSeats(command.performanceId(), seats);
        var quote = SeatHold.evaluate(seats, locked, command.amountMinor(), command.currency(), currency.get());
        if (!quote.accepted()) {
            repository.updateHold(command.bookingId(), HoldState.REJECTED, quote.rejectionReason());
            publish(command, seats, REJECTED, quote.amount(), currency.get(), null, quote.rejectionReason());
            return;
        }
        var expiresAt = repository.now().plusSeconds(holdSeconds);
        repository.activateHold(command.bookingId(), quote.amount(), expiresAt);
        repository.assignSeats(command.bookingId(), command.performanceId(), seats);
        publish(command, seats, HELD, quote.amount(), currency.get(), expiresAt, null);
    }

    private void updateHold(Command command, List<String> seats) {
        boolean confirming = command.action() == Action.CONFIRM;
        var found = repository.lockHold(command.bookingId());
        if (found.isEmpty() || !found.get().belongsTo(command.performanceId(), seats)) {
            if (confirming) {
                publish(command, seats, CONFIRMATION_REJECTED, 0, command.currency(), null, "HOLD_NOT_FOUND");
            }
            return;
        }

        var hold = found.get();
        if (hold.state() != HoldState.ACTIVE) {
            if (confirming) {
                publish(command, seats, hold.state() == HoldState.CONFIRMED ? CONFIRMED : CONFIRMATION_REJECTED,
                        hold.amount(), hold.currency(), hold.expiresAt(),
                        hold.state() == HoldState.CONFIRMED ? null : "HOLD_NOT_ACTIVE");
            }
            return;
        }

        var now = repository.now();
        var next = confirming ? hold.confirmAt(now) : hold.releaseAt(now);
        if (next == HoldState.CONFIRMED) {
            repository.updateHeldSeats(hold, SeatState.BOOKED);
            repository.updateHold(hold.bookingId(), next, null);
            publish(command, seats, CONFIRMED, hold.amount(), hold.currency(), hold.expiresAt(), null);
        } else {
            relinquish(hold, next);
            if (confirming) {
                publish(command, seats, CONFIRMATION_REJECTED, hold.amount(), hold.currency(),
                        hold.expiresAt(), "HOLD_EXPIRED");
            }
        }
    }

    @Transactional
    @Scheduled(fixedDelayString = "${ticket.hold-expiry-poll-ms:1000}")
    public void expireDueHolds() {
        for (var hold : repository.lockExpiredHolds()) {
            relinquish(hold, HoldState.EXPIRED);
        }
    }

    private void relinquish(SeatHold hold, HoldState state) {
        repository.updateHeldSeats(hold, SeatState.AVAILABLE);
        repository.updateHold(hold.bookingId(), state, null);
        outbox.saveSeatHoldResponseOutboxMessage(new SeatHoldResponseEventPayload(UUID.randomUUID(), hold.bookingId(), hold.performanceId(),
                state == HoldState.EXPIRED ? EXPIRED : RELEASED, hold.seats(), hold.amount(), hold.currency(),
                hold.expiresAt().toInstant().toEpochMilli(), null));
    }

    private void publish(Command command, List<String> seats, SeatHoldResponseEventPayload.Outcome outcome, long amount,
                         String currency, OffsetDateTime expiration, String reason) {
        outbox.saveSeatHoldResponseOutboxMessage(new SeatHoldResponseEventPayload(UUID.randomUUID(), command.bookingId(), command.performanceId(),
                outcome, seats, amount, currency, expiration == null ? null : expiration.toInstant().toEpochMilli(), reason));
    }
}
