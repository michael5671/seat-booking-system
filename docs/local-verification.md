# Local verification

Use Java 27, Maven, PostgreSQL, Kafka, and Schema Registry. Run Booking, Inventory, and Payment against separate databases. Their default ports are `8191`, `8192`, and `8182`.

| Configuration | Environment variables |
| --- | --- |
| Booking database | `BOOKING_DB_URL`, `BOOKING_DB_USERNAME`, `BOOKING_DB_PASSWORD` |
| Inventory database | `INVENTORY_DB_URL`, `INVENTORY_DB_USERNAME`, `INVENTORY_DB_PASSWORD` |
| Payment database | `PAYMENT_DB_URL`, `PAYMENT_DB_USERNAME`, `PAYMENT_DB_PASSWORD` |
| Kafka and Schema Registry | `TICKET_KAFKA_SERVERS`, `TICKET_SCHEMA_REGISTRY_URL`. For one broker, set `TICKET_KAFKA_REPLICAS=1` |
| PostgreSQL integration tests | `TICKET_TEST_DB_URL`, `TICKET_TEST_DB_USERNAME`, `TICKET_TEST_DB_PASSWORD` |
| Payment integration tests | `PAYMENT_TEST_DB_URL`, `PAYMENT_TEST_DB_USERNAME`, `PAYMENT_TEST_DB_PASSWORD` |

```powershell
mvn -pl seat-inventory-service/seat-inventory-container,booking-service/booking-container,payment-service/payment-container -am package
```

Run the three JARs in each container module's `target` directory. Start Inventory with `--spring.profiles.active=demo` to seed performance `00000000-0000-4000-8000-000000000102` with A12 and A13. Start Payment with `--spring.profiles.active=demo` against a disposable database to create its schema and seed the example customer with 500 USD credit. Follow the [API example](api-design.md), poll until `CONFIRMED`, then read `/bookings/{id}/tickets`. A different customer UUID without credit exercises `PAYMENT_FAILED` and seat release. Set `TICKET_HOLD_SECONDS` for a shorter demo hold.

Only Payment's `demo` profile runs `init-schema.sql`, which drops and recreates the Payment schema on every demo startup. The default profile never runs this destructive script; initialize a persistent Payment database separately before using that profile. Payment integration tests also run this script, so set `PAYMENT_TEST_DB_URL` to a dedicated disposable database.

The isolated PostgreSQL/Kafka check on 2026-12-20 produced these outcomes:

| Case | Booking result | Inventory result | Tickets |
| --- | --- | --- | --- |
| Seeded customer, valid credit | `CONFIRMED` | A13 `BOOKED` | One issued |
| Customer without credit | `PAYMENT_FAILED` | B01 `AVAILABLE` | None |

The isolated Compose project and its volumes were removed after verification. The late-payment refund branch is verified by Saga unit tests, not by this end-to-end check.

The Inventory integration suite creates a temporary schema in its configured test database and removes it afterward. Payment tests use their dedicated test database and reset the `payment` schema on startup. Without the corresponding test URL, these PostgreSQL tests are skipped. See the [load test plan](load-test-plan.md) for benchmark conditions.
