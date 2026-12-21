package com.seat.booking.system.payment.service.domain.outbox.scheduler;

import com.seat.booking.system.outbox.OutboxScheduler;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;
import com.seat.booking.system.payment.service.domain.ports.output.message.publisher.PaymentResponseMessagePublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Component
public class BookingOutboxScheduler implements OutboxScheduler {

    private final BookingOutboxHelper bookingOutboxHelper;
    private final PaymentResponseMessagePublisher paymentResponseMessagePublisher;

    public BookingOutboxScheduler(BookingOutboxHelper bookingOutboxHelper,
                                PaymentResponseMessagePublisher paymentResponseMessagePublisher) {
        this.bookingOutboxHelper = bookingOutboxHelper;
        this.paymentResponseMessagePublisher = paymentResponseMessagePublisher;
    }

    @Override
    @Transactional
    @Scheduled(fixedRateString = "${payment-service.outbox-scheduler-fixed-rate}",
            initialDelayString = "${payment-service.outbox-scheduler-initial-delay}")
    public void processOutboxMessage() {
        Optional<List<BookingOutboxMessage>> outboxMessagesResponse =
                bookingOutboxHelper.getBookingOutboxMessageByOutboxStatus(OutboxStatus.STARTED);
        if (outboxMessagesResponse.isPresent() && outboxMessagesResponse.get().size() > 0) {
            List<BookingOutboxMessage> outboxMessages = outboxMessagesResponse.get();
            log.info("Received {} BookingOutboxMessage with ids {}, sending to message bus!", outboxMessages.size(),
                    outboxMessages.stream().map(outboxMessage ->
                            outboxMessage.getId().toString()).collect(Collectors.joining(",")));
            outboxMessages.forEach(bookingOutboxMessage ->
                    paymentResponseMessagePublisher.publish(bookingOutboxMessage,
                            bookingOutboxHelper::updateOutboxMessage));
            log.info("{} BookingOutboxMessage sent to message bus!", outboxMessages.size());
        }
    }

}
