package com.food.ordering.system.booking.service.domain.outbox.scheduler;

import com.food.ordering.system.outbox.OutboxScheduler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Slf4j
@Component
public class SeatHoldRequestOutboxCleanerScheduler implements OutboxScheduler {
    private final SeatHoldRequestOutboxHelper helper;

    public SeatHoldRequestOutboxCleanerScheduler(SeatHoldRequestOutboxHelper helper) {
        this.helper = helper;
    }

    @Override
    @Scheduled(cron = "${ticket.outbox.cleanup-cron:@midnight}", zone = "UTC")
    public void processOutboxMessage() {
        int deleted = helper.deleteCompletedOutboxMessages();
        if (deleted > 0) {
            log.info("Deleted {} SeatHoldRequestOutboxMessage!", deleted);
        }
    }
}
