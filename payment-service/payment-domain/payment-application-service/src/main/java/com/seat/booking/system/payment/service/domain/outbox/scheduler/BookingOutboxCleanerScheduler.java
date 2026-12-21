package com.seat.booking.system.payment.service.domain.outbox.scheduler;

import com.seat.booking.system.outbox.OutboxScheduler;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class BookingOutboxCleanerScheduler implements OutboxScheduler {

    private final BookingOutboxHelper bookingOutboxHelper;

    public BookingOutboxCleanerScheduler(BookingOutboxHelper bookingOutboxHelper) {
        this.bookingOutboxHelper = bookingOutboxHelper;
    }

    @Override
    @Transactional
    @Scheduled(cron = "@midnight")
    public void processOutboxMessage() {
        Optional<List<BookingOutboxMessage>> outboxMessagesResponse =
                bookingOutboxHelper.getBookingOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED);
        if (outboxMessagesResponse.isPresent() && outboxMessagesResponse.get().size() > 0) {
            List<BookingOutboxMessage> outboxMessages = outboxMessagesResponse.get();
            log.info("Received {} BookingOutboxMessage for clean-up!", outboxMessages.size());
            bookingOutboxHelper.deleteBookingOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED);
            log.info("Deleted {} BookingOutboxMessage!", outboxMessages.size());
        }
    }
}
