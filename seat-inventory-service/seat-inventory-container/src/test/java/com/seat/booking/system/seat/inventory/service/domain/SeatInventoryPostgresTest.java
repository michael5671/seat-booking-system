package com.seat.booking.system.seat.inventory.service.domain;

import com.seat.booking.system.seat.inventory.service.domain.ports.input.message.listener.SeatHoldRequestMessageListener.Action;
import com.seat.booking.system.seat.inventory.service.domain.ports.input.message.listener.SeatHoldRequestMessageListener.Command;
import com.seat.booking.system.seat.inventory.service.domain.ports.input.service.SeatInventoryApplicationService;
import com.seat.booking.system.seat.inventory.service.domain.valueobject.SeatState;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "TICKET_TEST_DB_URL", matches = "jdbc:postgresql:.+")
@SpringBootTest(properties = {
        "kafka-consumer-config.auto-startup=false",
        "ticket.outbox.initial-delay-ms=3600000",
        "ticket.hold-expiry-poll-ms=3600000",
        "ticket.outbox.cleanup-cron=-"
}, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@DirtiesContext
class SeatInventoryPostgresTest {
    private static final String SCHEMA = "ticket_test_" + UUID.randomUUID().toString().replace("-", "");
    private static boolean schemaCreated;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private SeatHoldRequestMessageListenerImpl inventory;

    @Autowired
    private SeatInventoryApplicationService catalog;

    @MockitoBean
    private KafkaAdmin kafkaAdmin;

    private UUID performanceId;

    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry registry) throws SQLException {
        String url = System.getenv("TICKET_TEST_DB_URL");
        String user = Objects.requireNonNull(System.getenv("TICKET_TEST_DB_USERNAME"));
        String password = Objects.requireNonNull(System.getenv("TICKET_TEST_DB_PASSWORD"));
        executeSchemaStatement("CREATE SCHEMA " + SCHEMA);
        schemaCreated = true;
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> user);
        registry.add("spring.datasource.password", () -> password);
        registry.add("spring.datasource.hikari.schema", () -> SCHEMA);
    }

    @BeforeEach
    void setup() {
        UUID eventId = UUID.randomUUID();
        performanceId = UUID.randomUUID();
        new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
            nativeQuery("INSERT INTO ticket_event (id, title) VALUES (:id, 'Test concert')",
                    Map.of("id", eventId)).executeUpdate();
            nativeQuery("""
                    INSERT INTO performance (id, event_id, starts_at, currency)
                    VALUES (:id, :event, :time, 'USD')
                    """, Map.of("id", performanceId, "event", eventId, "time", OffsetDateTime.now().plusDays(1)))
                    .executeUpdate();
            nativeQuery("""
                    INSERT INTO performance_seat (performance_id, code, price_minor)
                    VALUES (:id, 'A12', 5000), (:id, 'A13', 5000)
                    """, Map.of("id", performanceId)).executeUpdate();
        });
    }

    @AfterAll
    static void cleanup() throws SQLException {
        if (schemaCreated) {
            executeSchemaStatement("DROP SCHEMA " + SCHEMA + " CASCADE");
        }
    }

    @Test
    void concurrentBookingsCannotBothHoldOneSeat() throws Exception {
        var go = new CountDownLatch(1);
        var ready = new CountDownLatch(2);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(() -> raceForSeat(ready, go));
            var second = workers.submit(() -> raceForSeat(ready, go));
            try {
                assertTrue(ready.await(5, TimeUnit.SECONDS));
            } finally {
                go.countDown();
            }
            first.get(15, TimeUnit.SECONDS);
            second.get(15, TimeUnit.SECONDS);
        }
        assertEquals(List.of("ACTIVE", "REJECTED"), nativeQuery(
                "SELECT state FROM seat_hold WHERE performance_id = :id ORDER BY state",
                Map.of("id", performanceId)).getResultList());
        assertEquals("HELD", stateOf("A12"));
    }

    @Test
    void aConflictingMultiSeatRequestLeavesItsOtherSeatAvailable() {
        submit(hold(UUID.randomUUID(), List.of("A12")));
        submit(hold(UUID.randomUUID(), List.of("A12", "A13")));
        assertEquals("HELD", stateOf("A12"));
        assertEquals("AVAILABLE", stateOf("A13"));
        var started = (Number) nativeQuery("""
                SELECT count(*) FROM seat_hold_response_outbox o
                JOIN seat_hold h ON h.booking_id = o.saga_id
                WHERE h.performance_id = :id AND o.outbox_status = 'STARTED'
                """, Map.of("id", performanceId)).getSingleResult();
        assertEquals(2L, started.longValue());
    }

    @Test
    void replayedHoldCommandDoesNotCreateAnotherOutcome() {
        var command = hold(UUID.randomUUID(), List.of("A12"));
        submit(command);
        submit(command);

        assertEquals("HELD", stateOf("A12"));
        var results = (Number) nativeQuery(
                "SELECT count(*) FROM seat_hold_response_outbox WHERE saga_id = :booking",
                Map.of("booking", command.bookingId())).getSingleResult();
        assertEquals(1L, results.longValue());
    }

    @Test
    void expirationReleasesTheSeatAndStaleConfirmationCannotTakeItBack() {
        UUID first = UUID.randomUUID();
        submit(hold(first, List.of("A12")));
        update("""
                UPDATE seat_hold SET expires_at = clock_timestamp() - interval '1 second'
                WHERE booking_id = :id
                """, Map.of("id", first));
        inventory.expireDueHolds();
        assertEquals("AVAILABLE", stateOf("A12"));

        UUID second = UUID.randomUUID();
        submit(hold(second, List.of("A12")));
        submit(new Command(UUID.randomUUID(), first, performanceId, Action.CONFIRM, List.of("A12"), 5000, "USD"));
        assertEquals(second, nativeQuery("""
                SELECT booking_id FROM performance_seat WHERE performance_id = :id AND code = 'A12'
                """, Map.of("id", performanceId)).getSingleResult());
        assertEquals("HELD", stateOf("A12"));
    }

    @Test
    void catalogProjectionRefreshesAndAvailabilityComesFromTheLiveSeatRow() {
        var created = catalog.find(performanceId);
        assertEquals(List.of("A12", "A13"), created.seats().stream().map(seat -> seat.code()).toList());

        update("UPDATE ticket_event SET title = 'Updated concert' WHERE id = :id", Map.of("id", created.eventId()));
        update("UPDATE performance_seat SET price_minor = 5500 WHERE performance_id = :id AND code = 'A12'",
                Map.of("id", created.id()));

        var beforeHold = catalog.find(created.id());
        assertEquals("Updated concert", beforeHold.eventTitle());
        assertEquals(5500L, beforeHold.seats().getFirst().priceMinor());
        assertEquals(SeatState.AVAILABLE, beforeHold.seats().getFirst().state());
        var viewFileBeforeHold = catalogViewFile();

        submit(new Command(UUID.randomUUID(), UUID.randomUUID(), created.id(), Action.HOLD,
                List.of("A12"), 5500L, "USD"));
        var afterHold = catalog.find(created.id());
        assertEquals(5500L, afterHold.seats().getFirst().priceMinor());
        assertEquals(SeatState.HELD, afterHold.seats().getFirst().state());
        assertEquals(SeatState.AVAILABLE, afterHold.seats().getLast().state());
        assertEquals(viewFileBeforeHold, catalogViewFile(), "A hold must not trigger a catalog refresh");
    }

    private Void raceForSeat(CountDownLatch ready, CountDownLatch go) throws InterruptedException {
        ready.countDown();
        if (!go.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrency test did not start");
        }
        submit(hold(UUID.randomUUID(), List.of("A12")));
        return null;
    }

    private void submit(Command message) {
        inventory.receive(message);
    }

    private Command hold(UUID booking, List<String> seats) {
        return new Command(UUID.randomUUID(), booking, performanceId, Action.HOLD, seats, seats.size() * 5000L, "USD");
    }

    private Object stateOf(String seat) {
        return nativeQuery("SELECT state FROM performance_seat WHERE performance_id = :id AND code = :code",
                Map.of("id", performanceId, "code", seat)).getSingleResult();
    }

    private long catalogViewFile() {
        var file = (Number) nativeQuery("""
                SELECT CAST(pg_relation_filenode('performance_catalog_m_view') AS bigint)
                """, Map.of()).getSingleResult();
        return file.longValue();
    }

    private void update(String sql, Map<String, ?> parameters) {
        new TransactionTemplate(transactionManager)
                .executeWithoutResult(transaction -> nativeQuery(sql, parameters).executeUpdate());
    }

    private Query nativeQuery(String sql, Map<String, ?> parameters) {
        var query = entityManager.createNativeQuery(sql);
        parameters.forEach(query::setParameter);
        return query;
    }

    private static void executeSchemaStatement(String sql) throws SQLException {
        try (var connection = DriverManager.getConnection(System.getenv("TICKET_TEST_DB_URL"),
                System.getenv("TICKET_TEST_DB_USERNAME"), System.getenv("TICKET_TEST_DB_PASSWORD"));
             var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
