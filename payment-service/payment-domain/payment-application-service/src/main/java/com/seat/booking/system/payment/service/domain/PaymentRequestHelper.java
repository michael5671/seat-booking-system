package com.seat.booking.system.payment.service.domain;

import com.seat.booking.system.domain.valueobject.CustomerId;
import com.seat.booking.system.domain.valueobject.Money;
import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.domain.dto.PaymentRequest;
import com.seat.booking.system.payment.service.domain.entity.CreditEntry;
import com.seat.booking.system.payment.service.domain.entity.CreditHistory;
import com.seat.booking.system.payment.service.domain.entity.Payment;
import com.seat.booking.system.payment.service.domain.event.PaymentEvent;
import com.seat.booking.system.payment.service.domain.exception.PaymentApplicationServiceException;
import com.seat.booking.system.payment.service.domain.exception.PaymentNotFoundException;
import com.seat.booking.system.payment.service.domain.mapper.PaymentDataMapper;
import com.seat.booking.system.payment.service.domain.outbox.model.BookingOutboxMessage;
import com.seat.booking.system.payment.service.domain.outbox.scheduler.BookingOutboxHelper;
import com.seat.booking.system.payment.service.domain.ports.output.message.publisher.PaymentResponseMessagePublisher;
import com.seat.booking.system.payment.service.domain.ports.output.repository.CreditEntryRepository;
import com.seat.booking.system.payment.service.domain.ports.output.repository.CreditHistoryRepository;
import com.seat.booking.system.payment.service.domain.ports.output.repository.PaymentRepository;
import com.seat.booking.system.payment.service.domain.valueobject.CreditEntryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
public class PaymentRequestHelper {

    private final PaymentDomainService paymentDomainService;
    private final PaymentDataMapper paymentDataMapper;
    private final PaymentRepository paymentRepository;
    private final CreditEntryRepository creditEntryRepository;
    private final CreditHistoryRepository creditHistoryRepository;
    private final BookingOutboxHelper bookingOutboxHelper;
    private final PaymentResponseMessagePublisher paymentResponseMessagePublisher;

    public PaymentRequestHelper(PaymentDomainService paymentDomainService,
                                PaymentDataMapper paymentDataMapper,
                                PaymentRepository paymentRepository,
                                CreditEntryRepository creditEntryRepository,
                                CreditHistoryRepository creditHistoryRepository,
                                BookingOutboxHelper bookingOutboxHelper,
                                PaymentResponseMessagePublisher paymentResponseMessagePublisher) {
        this.paymentDomainService = paymentDomainService;
        this.paymentDataMapper = paymentDataMapper;
        this.paymentRepository = paymentRepository;
        this.creditEntryRepository = creditEntryRepository;
        this.creditHistoryRepository = creditHistoryRepository;
        this.bookingOutboxHelper = bookingOutboxHelper;
        this.paymentResponseMessagePublisher = paymentResponseMessagePublisher;
    }

    @Transactional
    public void persistPayment(PaymentRequest paymentRequest) {
        if (publishIfOutboxMessageProcessedForPayment(paymentRequest, PaymentStatus.COMPLETED)
                || publishIfOutboxMessageProcessedForPayment(paymentRequest, PaymentStatus.FAILED)) {
            log.info("An outbox message with saga id: {} is already saved to database!",
                    paymentRequest.getSagaId());
            return;
        }

        log.info("Received payment complete event for booking id: {}", paymentRequest.getBookingId());
        Payment payment = paymentDataMapper.paymentRequestModelToPayment(paymentRequest);
        CreditEntry creditEntry = getCreditEntry(payment.getCustomerId());
        List<CreditHistory> creditHistories = getCreditHistory(payment.getCustomerId());
        List<String> failureMessages = new ArrayList<>();
        PaymentEvent paymentEvent =
                paymentDomainService.validateAndInitiatePayment(payment, creditEntry, creditHistories, failureMessages);
        persistDbObjects(payment, creditEntry, creditHistories, failureMessages);

        bookingOutboxHelper.saveBookingOutboxMessage(paymentDataMapper.paymentEventToBookingEventPayload(paymentEvent),
                paymentEvent.getPayment().getPaymentStatus(),
                OutboxStatus.STARTED,
                UUID.fromString(paymentRequest.getSagaId()));
    }

    @Transactional
    public void persistCancelPayment(PaymentRequest paymentRequest) {
        if (publishIfOutboxMessageProcessedForPayment(paymentRequest, PaymentStatus.CANCELLED)) {
            log.info("An outbox message with saga id: {} is already saved to database!",
                    paymentRequest.getSagaId());
            return;
        }

        log.info("Received payment rollback event for booking id: {}", paymentRequest.getBookingId());
        Optional<Payment> paymentResponse = paymentRepository
                .findByBookingId(UUID.fromString(paymentRequest.getBookingId()));
        if (paymentResponse.isEmpty()) {
            log.error("Payment with booking id: {} could not be found!", paymentRequest.getBookingId());
            throw new PaymentNotFoundException("Payment with booking id: " +
                    paymentRequest.getBookingId() + " could not be found!");
        }
        Payment payment = paymentResponse.get();
        CreditEntry creditEntry = getCreditEntry(payment.getCustomerId());
        List<CreditHistory> creditHistories = getCreditHistory(payment.getCustomerId());
        List<String> failureMessages = new ArrayList<>();
        PaymentEvent paymentEvent = paymentDomainService
                .validateAndCancelPayment(payment, creditEntry, creditHistories, failureMessages);
        persistDbObjects(payment, creditEntry, creditHistories, failureMessages);

        bookingOutboxHelper.saveBookingOutboxMessage(paymentDataMapper.paymentEventToBookingEventPayload(paymentEvent),
                paymentEvent.getPayment().getPaymentStatus(),
                OutboxStatus.STARTED,
                UUID.fromString(paymentRequest.getSagaId()));

    }

    private CreditEntry getCreditEntry(CustomerId customerId) {
        return creditEntryRepository.findByCustomerId(customerId).orElseGet(() -> CreditEntry.builder()
                .creditEntryId(new CreditEntryId(UUID.randomUUID()))
                .customerId(customerId)
                .totalCreditAmount(Money.ZERO)
                .build());
    }

    private List<CreditHistory> getCreditHistory(CustomerId customerId) {
        return creditHistoryRepository.findByCustomerId(customerId).map(ArrayList::new).orElseGet(ArrayList::new);
    }

    private void persistDbObjects(Payment payment,
                                  CreditEntry creditEntry,
                                  List<CreditHistory> creditHistories,
                                  List<String> failureMessages) {
        paymentRepository.save(payment);
        if (failureMessages.isEmpty()) {
            creditEntryRepository.save(creditEntry);
            creditHistoryRepository.save(creditHistories.get(creditHistories.size() - 1));
        }
    }

    private boolean publishIfOutboxMessageProcessedForPayment(PaymentRequest paymentRequest,
                                                              PaymentStatus paymentStatus) {
        Optional<BookingOutboxMessage> bookingOutboxMessage =
                bookingOutboxHelper.getCompletedBookingOutboxMessageBySagaIdAndPaymentStatus(
                        UUID.fromString(paymentRequest.getSagaId()),
                        paymentStatus);
        if (bookingOutboxMessage.isPresent()) {
            paymentResponseMessagePublisher.publish(bookingOutboxMessage.get(), bookingOutboxHelper::updateOutboxMessage);
            return true;
        }
        return false;
    }

}
