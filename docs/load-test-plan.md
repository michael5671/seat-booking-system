# Load test plan

**Metric** · Percentage of booking requests that reach `PENDING_PAYMENT` within 5 seconds of `POST /bookings`, at a stated arrival rate. Observe the result through Booking. A `202` alone is insufficient.

1. Use isolated Kafka and PostgreSQL. Seed 1,000 available seats and send one unique seat and idempotency key per request.
2. After warm-up, test `0.5`, `1`, `2`, and `4` requests per second for 60 seconds each. Use fresh data per run and poll every 250 ms. Give the final arrivals their 5-second deadline.
3. Compare the default 1,000 ms outbox delay with 100 ms at the same offered load, database, and broker settings. Treat holds that miss the deadline as unsuccessful for that window.
4. Run a separate competing-seat check. Exactly one request may hold the seat.

The benchmark covers the hold workflow. No load results are recorded yet.
