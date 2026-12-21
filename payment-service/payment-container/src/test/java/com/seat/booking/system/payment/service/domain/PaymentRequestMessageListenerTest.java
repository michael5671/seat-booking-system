package com.seat.booking.system.payment.service.domain;

import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.outbox.OutboxStatus;
import com.seat.booking.system.payment.service.dataaccess.creditentry.entity.CreditEntryEntity;
import com.seat.booking.system.payment.service.dataaccess.creditentry.repository.CreditEntryJpaRepository;
import com.seat.booking.system.payment.service.dataaccess.credithistory.entity.CreditHistoryEntity;
import com.seat.booking.system.payment.service.dataaccess.credithistory.repository.CreditHistoryJpaRepository;
import com.seat.booking.system.payment.service.dataaccess.outbox.entity.BookingOutboxEntity;
import com.seat.booking.system.payment.service.dataaccess.outbox.repository.BookingOutboxJpaRepository;
import com.seat.booking.system.payment.service.dataaccess.payment.repository.PaymentJpaRepository;
import com.seat.booking.system.payment.service.domain.dto.PaymentRequest;
import com.seat.booking.system.payment.service.domain.ports.input.message.listener.PaymentRequestMessageListener;
import com.seat.booking.system.payment.service.domain.valueobject.TransactionType;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.seat.booking.system.saga.booking.SagaConstants.BOOKING_SAGA_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Slf4j
@EnabledIfEnvironmentVariable(named = "PAYMENT_TEST_DB_URL", matches = "jdbc:postgresql:.+")
@SpringBootTest(classes = PaymentServiceApplication.class, properties = {
        "kafka-consumer-config.auto-startup=false",
        "payment-service.outbox-scheduler-initial-delay=3600000",
        "spring.sql.init.mode=always"
})
public class PaymentRequestMessageListenerTest {

    @DynamicPropertySource
    static void paymentDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("PAYMENT_TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("PAYMENT_TEST_DB_USERNAME"));
        registry.add("spring.datasource.password", () -> System.getenv("PAYMENT_TEST_DB_PASSWORD"));
    }

    @Autowired
    private PaymentRequestMessageListener paymentRequestMessageListener;

    @Autowired
    private BookingOutboxJpaRepository bookingOutboxJpaRepository;

    @Autowired
    private CreditEntryJpaRepository creditEntryJpaRepository;

    @Autowired
    private CreditHistoryJpaRepository creditHistoryJpaRepository;

    @Autowired
    private PaymentJpaRepository paymentJpaRepository;

    private final static String CUSTOMER_ID = "d215b5f8-0249-4dc5-89a3-51fd148cfb41";
    private final static BigDecimal PRICE = new BigDecimal("100");

    @Test
    void testDoublePayment() {
        String sagaId = UUID.randomUUID().toString();
        paymentRequestMessageListener.completePayment(getPaymentRequest(sagaId));
        try {
            paymentRequestMessageListener.completePayment(getPaymentRequest(sagaId));
        } catch (DataAccessException e) {
            log.error("DataAccessException occurred with sql state: {}",
                    ((PSQLException) Objects.requireNonNull(e.getRootCause())).getSQLState());
        }
        assertBookingOutbox(sagaId);
    }

    @Test
    void testDoublePaymentWithThreads() {
        String sagaId = UUID.randomUUID().toString();
        ExecutorService executor = null;

        try {
            executor = Executors.newFixedThreadPool(2);
            List<Callable<Object>> tasks = new ArrayList<>();

            tasks.add(Executors.callable(() -> {
                try {
                    paymentRequestMessageListener.completePayment(getPaymentRequest(sagaId));
                } catch (DataAccessException e) {
                    log.error("DataAccessException occurred for thread 1 with sql state: {}",
                            ((PSQLException) Objects.requireNonNull(e.getRootCause())).getSQLState());
                }
            }));

            tasks.add(Executors.callable(() -> {
                try {
                    paymentRequestMessageListener.completePayment(getPaymentRequest(sagaId));
                } catch (DataAccessException e) {
                    log.error("DataAccessException occurred for thread 2 with sql state: {}",
                            ((PSQLException) Objects.requireNonNull(e.getRootCause())).getSQLState());
                }
            }));

            executor.invokeAll(tasks);

            assertBookingOutbox(sagaId);
        } catch (InterruptedException e) {
            log.error("Error calling complete payment!", e);
        } finally {
            if (executor != null) {
                executor.shutdown();
            }
        }
    }

    @Test
    void concurrentBookingsCannotSpendTheSameCreditTwice() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID creditEntryId = UUID.randomUUID();
        UUID firstBookingId = UUID.randomUUID();
        UUID secondBookingId = UUID.randomUUID();
        creditEntryJpaRepository.save(CreditEntryEntity.builder()
                .id(creditEntryId)
                .customerId(customerId)
                .totalCreditAmount(new BigDecimal("500.00"))
                .build());
        creditHistoryJpaRepository.save(CreditHistoryEntity.builder()
                .id(UUID.randomUUID())
                .customerId(customerId)
                .amount(new BigDecimal("500.00"))
                .type(TransactionType.CREDIT)
                .build());

        var start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> completeAfter(start,
                    paymentRequest(customerId, firstBookingId)));
            Future<?> second = executor.submit(() -> completeAfter(start,
                    paymentRequest(customerId, secondBookingId)));
            start.countDown();
            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        var statuses = Set.of(
                paymentJpaRepository.findByBookingId(firstBookingId).orElseThrow().getStatus(),
                paymentJpaRepository.findByBookingId(secondBookingId).orElseThrow().getStatus());
        assertEquals(Set.of(PaymentStatus.COMPLETED, PaymentStatus.FAILED), statuses);
        assertEquals(0, creditEntryJpaRepository.findById(creditEntryId).orElseThrow()
                .getTotalCreditAmount().compareTo(new BigDecimal("100.00")));
        assertEquals(2, creditHistoryJpaRepository.findByCustomerId(customerId).orElseThrow().size());
    }

    private void completeAfter(CountDownLatch start, PaymentRequest request) {
        try {
            start.await();
            paymentRequestMessageListener.completePayment(request);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(failure);
        }
    }

    private PaymentRequest paymentRequest(UUID customerId, UUID bookingId) {
        return PaymentRequest.builder()
                .id(UUID.randomUUID().toString())
                .sagaId(bookingId.toString())
                .bookingId(bookingId.toString())
                .paymentRequestStatus(com.seat.booking.system.domain.valueobject.PaymentRequestStatus.PENDING)
                .customerId(customerId.toString())
                .price(new BigDecimal("400.00"))
                .createdAt(Instant.now())
                .build();
    }

    private void assertBookingOutbox(String sagaId) {
        Optional<BookingOutboxEntity> bookingOutboxEntity = bookingOutboxJpaRepository
                .findByTypeAndSagaIdAndPaymentStatusAndOutboxStatus(BOOKING_SAGA_NAME,
                        UUID.fromString(sagaId),
                        PaymentStatus.COMPLETED,
                        OutboxStatus.STARTED);
        assertTrue(bookingOutboxEntity.isPresent());
        assertEquals(bookingOutboxEntity.get().getSagaId().toString(), sagaId);
    }

    private PaymentRequest getPaymentRequest(String sagaId) {
        return PaymentRequest.builder()
                .id(UUID.randomUUID().toString())
                .sagaId(sagaId)
                .bookingId(UUID.randomUUID().toString())
                .paymentRequestStatus(com.seat.booking.system.domain.valueobject.PaymentRequestStatus.PENDING)
                .customerId(CUSTOMER_ID)
                .price(PRICE)
                .createdAt(Instant.now())
                .build();
    }

}
