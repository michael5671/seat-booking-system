package com.seat.booking.system.seat.inventory.service.domain;

import com.seat.booking.system.seat.inventory.service.domain.outbox.scheduler.SeatHoldResponseOutboxScheduler;
import com.seat.booking.system.outbox.PostgresOutboxCdc;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
class OutboxCdcConfiguration {
    @Bean(initMethod = "start", destroyMethod = "close")
    @ConditionalOnProperty(name = "ticket.outbox.cdc.enabled", havingValue = "true")
    PostgresOutboxCdc outboxCdc(SeatHoldResponseOutboxScheduler scheduler,
            @Value("${spring.datasource.url}") String url,
            @Value("${ticket.outbox.cdc.username:${spring.datasource.username}}") String user,
            @Value("${ticket.outbox.cdc.password:${spring.datasource.password}}") String password) {
        return new PostgresOutboxCdc(url, user, password, "ticket_inventory_outbox", scheduler::dispatchBatch);
    }

    @Bean
    @ConditionalOnProperty(name = "ticket.outbox.cdc.enabled", havingValue = "false", matchIfMissing = true)
    ScheduledDispatch scheduledDispatch(SeatHoldResponseOutboxScheduler scheduler) {
        return new ScheduledDispatch(scheduler);
    }

    static class ScheduledDispatch {
        private final SeatHoldResponseOutboxScheduler scheduler;

        ScheduledDispatch(SeatHoldResponseOutboxScheduler scheduler) {
            this.scheduler = scheduler;
        }

        @Scheduled(fixedDelayString = "${ticket.outbox.poll-ms:1000}",
                initialDelayString = "${ticket.outbox.initial-delay-ms:1000}")
        void dispatch() {
            scheduler.processOutboxMessage();
        }
    }
}
