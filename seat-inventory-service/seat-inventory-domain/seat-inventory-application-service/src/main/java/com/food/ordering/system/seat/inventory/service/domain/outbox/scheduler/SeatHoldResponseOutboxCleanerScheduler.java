package com.food.ordering.system.seat.inventory.service.domain.outbox.scheduler;

import com.food.ordering.system.outbox.OutboxScheduler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Slf4j
@Component
public class SeatHoldResponseOutboxCleanerScheduler implements OutboxScheduler {
    private final SeatHoldResponseOutboxHelper helper;

    public SeatHoldResponseOutboxCleanerScheduler(SeatHoldResponseOutboxHelper helper) {
        this.helper = helper;
    }

    @Override
    @Scheduled(cron = "${ticket.outbox.cleanup-cron:@midnight}", zone = "UTC")
    public void processOutboxMessage() {
        int deleted = helper.deleteCompletedOutboxMessages();
        if (deleted > 0) {
            log.info("Deleted {} SeatHoldResponseOutboxMessage!", deleted);
        }
    }
}
