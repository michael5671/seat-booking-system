# Local verification

Use Java 27, Maven, PostgreSQL, Kafka, and Schema Registry. Run Booking and Inventory against separate databases. Inventory defaults to port `8192` and Booking to `8191`.

| Configuration | Environment variables |
| --- | --- |
| Booking database | `BOOKING_DB_URL`, `BOOKING_DB_USERNAME`, `BOOKING_DB_PASSWORD` |
| Inventory database | `INVENTORY_DB_URL`, `INVENTORY_DB_USERNAME`, `INVENTORY_DB_PASSWORD` |
| Kafka and Schema Registry | `TICKET_KAFKA_SERVERS`, `TICKET_SCHEMA_REGISTRY_URL`. For one broker, set `TICKET_KAFKA_REPLICAS=1` |
| PostgreSQL integration tests | `TICKET_TEST_DB_URL`, `TICKET_TEST_DB_USERNAME`, `TICKET_TEST_DB_PASSWORD` |

```powershell
mvn -pl seat-inventory-service/seat-inventory-container,booking-service/booking-container -am package
```

Run the JAR in each container module's `target` directory. Start Inventory with `--spring.profiles.active=demo` to seed performance `00000000-0000-4000-8000-000000000102` with A12 and A13. Follow the [API example](api-design.md), check the booking status, and try a conflicting selection. Set `TICKET_HOLD_SECONDS` for a shorter demo hold.

The integration suite creates a temporary schema in the configured test database and removes it afterward. With no test URL, PostgreSQL tests are skipped. See the [load test plan](load-test-plan.md) for benchmark conditions.
