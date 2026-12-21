# Seat hold benchmark

From the repository root in Windows PowerShell, with Docker Desktop, Maven, and JDK 27 available:

```powershell
.\scripts\Run-SeatHoldBenchmark.ps1
```

The default workload is 20 POST requests per second for 60 seconds, with 2,000 available seats. Try a short smoke run with:

```powershell
.\scripts\Run-SeatHoldBenchmark.ps1 -Rate 2 -Seconds 5 -Seats 10
```

Pass `-JdkHome` if your JDK is in a different directory. The runner builds Booking and Seat Inventory and reuses the project Compose files and environment for ZooKeeper, three Kafka brokers, Schema Registry, Kafka Manager, and topic initialization. A benchmark override adds PostgreSQL, isolated volumes, loopback ports, and readiness checks. The runner verifies three partitions and replication factor three on both seat-hold topics before sending traffic. Loopback ports are `42181` (ZooKeeper), `19092/29092/39092` (Kafka), `45882` (Schema Registry), `49000` (Kafka Manager), `45433` (PostgreSQL), and `48191/48192` (the services). Run one benchmark at a time and keep these ports free.

The Java driver seeds a future performance with one available seat per request before timing starts. It submits unique seats and idempotency keys and polls Booking every 200 ms until the API reports `PENDING_PAYMENT` or the per-request deadline expires. This benchmark measures the seat-hold stage only; it does not start Payment or measure the full Booking Saga. The runner defaults to 15 seconds. Pass -DeadlineSeconds 10 to compare against older runs. The output includes the actual send count, holds completed per second within the arrival window, late successes, the proportion held within the deadline, p95 and maximum observed latency across successes, error counts, and outbox snapshots. The runner also joins request-timing.csv to Booking transaction-completion logs by booking ID to report p95, p99, and max on all successful holds, including those observed after the client deadline.

The runner targets one backlog sample every five seconds (individual samples may take longer) and continues after the Java driver exits until every expected booking has left PENDING_HOLD. The default drain limit is 600 seconds after driver exit. Use -DrainTimeoutSeconds to change it. The runner records the drain duration and counts of held, rejected, expired, pending, and missing bookings. Reaching the limit with unfinished requests makes the run fail after it records the available results. The CSV is saved as `backlog.csv` and included in `result.txt`. Each row records `PENDING_HOLD` bookings, `STARTED` rows from both outboxes, Inventory command lag, and Booking result lag. Elapsed time is relative to sampler launch, just before the driver. PostgreSQL and Kafka are queried in sequence, so each row is an approximate snapshot. `NA` means a lag or count was unavailable. Use the same sampling setup for comparable runs.

The runner prints the result and log directory under `$env:TEMP`. It stops its Java processes and removes its Compose project and volumes after the run. Pass `-KeepEnvironment` to preserve the Docker stack for investigation, then use the printed cleanup command before the next run.

### Booking outbox and polling experiments

The runner defaults to Booking and Inventory outbox delay of 1,000 ms, no Booking JDBC write batching, and 200 ms client polling. Change one treatment at a time. Each command creates a fresh stack.

```powershell
.\scripts\Run-SeatHoldBenchmark.ps1 -BookingOutboxDelayMs 250
.\scripts\Run-SeatHoldBenchmark.ps1 -BookingOutboxDelayMs 250 -BookingJdbcBatchSize 50
.\scripts\Run-SeatHoldBenchmark.ps1 -BookingOutboxDelayMs 250 -BookingJdbcBatchSize 50 -PollIntervalMs 1000
```

The JDBC option only applies to Booking. The polling interval applies to the load driver. When comparing polling intervals, read the API-observed deadline rate alongside server-side timings because the interval changes both GET load and observation delay.

### Outbox CDC and Booking status cache

```powershell
.\scripts\Run-SeatHoldBenchmark.ps1 -BookingOutboxDelayMs 250 -BookingJdbcBatchSize 50 -EnableOutboxCdc -EnableBookingStatusCache
```

Both switches can be tested independently. The runner uses PostgreSQL logical WAL with an insert-only publication for each outbox. The replicated column is the row ID. A PgJDBC reader wakes the existing dispatcher, which reads bounded batches from JPA and publishes using the existing Kafka/Avro contracts. In CDC mode, the regular outbox dispatch scheduler is disabled. The CDC worker recovers pending rows after connecting or reconnecting and retries a partially acknowledged batch after one second, even if there is no new WAL insert. The scheduled dispatch bean is used only when CDC is disabled. The WAL signal can be replayed. The outbox stays authoritative and Kafka delivery remains at least once.

To enable CDC outside the benchmark, use `wal_level=logical` and provision enough logical replication slots and WAL senders. Run these statements in the corresponding database after creating its schema:

```sql
-- Booking database
CREATE PUBLICATION ticket_outbox_inserts
    FOR TABLE seat_hold_request_outbox (id), payment_request_outbox (id) WITH (publish = 'insert');
SELECT * FROM pg_create_logical_replication_slot('ticket_booking_outbox', 'pgoutput');

-- Seat Inventory database
CREATE PUBLICATION ticket_outbox_inserts
    FOR TABLE seat_hold_response_outbox (id) WITH (publish = 'insert');
SELECT * FROM pg_create_logical_replication_slot('ticket_inventory_outbox', 'pgoutput');
```

Enable `ticket.outbox.cdc.enabled` with one active reader per slot. Provide a replication-capable user through `ticket.outbox.cdc.username` and `ticket.outbox.cdc.password` if it differs from the service datasource. Configure and monitor WAL retention for the slots. The benchmark limits slot WAL retention to 512 MB and removes its PostgreSQL volume after the run.

The optional `ticket.booking.status-cache.enabled` flag enables an in-process Caffeine cache. The key includes booking ID and customer ID. Hits skip JPA. Misses select one flat booking row with no lazy relationships or per-seat queries. Missing bookings are not cached. Local status changes invalidate the key after commit. Other instances can serve a cached value until its one-second expiry.

### Polling and partition experiments

The following overrides apply only to one isolated benchmark run. The project defaults remain 3 partitions, 3 consumers, and fixed 200 ms polling.

```powershell
.\scripts\Run-SeatHoldBenchmark.ps1 -EnableOutboxCdc -EnableBookingStatusCache -PollIntervalMs 200 -MaxPollIntervalMs 5000
.\scripts\Run-SeatHoldBenchmark.ps1 -EnableOutboxCdc -EnableBookingStatusCache -KafkaPartitions 6 -ConsumerConcurrency 6
```

With `-MaxPollIntervalMs`, each client doubles its polling interval after a pending response up to that limit. A value of 0 keeps polling fixed. The partition override changes both seat-hold topics in the new test stack and the consumer concurrency override changes both services. Compare server-side POST-to-Booking-commit p95/p99 over all 1,200 requests, the number observed by clients within 15 seconds, and Kafka lag. Do not compare API-observed latency calculated only from the few requests that finish before the deadline. Results from the 19 December runs are in local `Report.md`.

### Contended-seat consistency run

Use `-AllowSeatContention` to cycle requests over fewer seats than bookings. Use `-WriteOnly` to send POST without GET polling; the runner waits for all bookings to leave `PENDING_HOLD` and verifies final Booking and Inventory counters, duplicate active holds per seat, and seat ownership. Set `-HoldSeconds` longer than the load plus drain window so expiration does not change the expected outcome. `-QuietProducerLogs` suppresses per-message producer INFO payloads for this benchmark run only. These options do not change the service defaults.

```powershell
.\scripts\Run-SeatHoldBenchmark.ps1 -Rate 100 -Seconds 1000 -Seats 2000 -AllowSeatContention -WriteOnly -HoldSeconds 14400 -DrainTimeoutSeconds 7200 -EnableOutboxCdc -BookingJdbcBatchSize 50 -QuietProducerLogs
```

The test sends **100,000 booking attempts**, with a maximum of 2,000 successful holds while the first hold per seat remains active. A client timeout can occur after the booking has committed; record HTTP 202 and timeout counts separately from database consistency. `Report.md` contains the measured result and limitations. This is an offered rate of 100 POST/s, not a claim that the Saga completes 100 bookings/s.
