package com.seat.booking.system.booking.service.domain;

import com.seat.booking.system.booking.service.domain.outbox.scheduler.SeatHoldRequestOutboxScheduler;
import com.seat.booking.system.booking.service.domain.outbox.scheduler.PaymentRequestOutboxScheduler;
import com.seat.booking.system.outbox.OutboxDispatchResult;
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
    PostgresOutboxCdc outboxCdc(SeatHoldRequestOutboxScheduler scheduler,
            PaymentRequestOutboxScheduler paymentScheduler,
            @Value("${spring.datasource.url}") String url,
            @Value("${ticket.outbox.cdc.username:${spring.datasource.username}}") String user,
            @Value("${ticket.outbox.cdc.password:${spring.datasource.password}}") String password) {
        return new PostgresOutboxCdc(url, user, password, "ticket_booking_outbox", () -> {
            var seats = scheduler.dispatchBatch();
            var payments = paymentScheduler.dispatchBatch();
            return new OutboxDispatchResult(seats.selected() + payments.selected(),
                    seats.acknowledged() + payments.acknowledged());
        });
    }

    @Bean
    @ConditionalOnProperty(name = "ticket.outbox.cdc.enabled", havingValue = "false", matchIfMissing = true)
    ScheduledDispatch scheduledDispatch(SeatHoldRequestOutboxScheduler scheduler,
                                       PaymentRequestOutboxScheduler paymentScheduler) {
        return new ScheduledDispatch(scheduler, paymentScheduler);
    }

    static class ScheduledDispatch {
        private final SeatHoldRequestOutboxScheduler scheduler;
        private final PaymentRequestOutboxScheduler paymentScheduler;

        ScheduledDispatch(SeatHoldRequestOutboxScheduler scheduler,
                          PaymentRequestOutboxScheduler paymentScheduler) {
            this.scheduler = scheduler;
            this.paymentScheduler = paymentScheduler;
        }

        @Scheduled(fixedDelayString = "${ticket.outbox.poll-ms:1000}",
                initialDelayString = "${ticket.outbox.initial-delay-ms:1000}")
        void dispatch() {
            scheduler.processOutboxMessage();
            paymentScheduler.processOutboxMessage();
        }
    }
}
