# Booking payment Saga

Booking coordinates payment and seat confirmation by booking ID. Payment uses the lecture's credit ledger and transactional outbox pattern; no external payment provider is connected.

![Booking and Payment message flow](diagrams/payment-service-flow.svg)

[Open flow diagram](diagrams/payment-service-flow.html) · [SVG](diagrams/payment-service-flow.svg)

1. Inventory returns `HELD`. Booking records `PENDING_PAYMENT` and a `PENDING` payment request in the same transaction. Its outbox publishes to `ticket-payment-request`.
2. Payment debits customer credit or records `FAILED`, then saves a response in `payment.booking_outbox` within its transaction. The Payment outbox publisher sends it to `ticket-payment-response`.
3. On `COMPLETED`, Booking records `CONFIRMING_SEATS` and a `CONFIRM` seat command. Inventory marks the held seats `BOOKED`; Booking receives `CONFIRMED` and issues one ticket per seat.
4. On `FAILED`, Booking sends `RELEASE`. Inventory returns the seats to `AVAILABLE`; Booking ends at `PAYMENT_FAILED`.
5. If a hold expires before a successful payment response, Booking sends a `CANCELLED` payment request. Payment restores credit and returns `CANCELLED`; Booking ends at `REFUNDED`.

Kafka uses booking ID as the key. Inventory deduplicates commands by message ID, while Booking guards state transitions and stores tickets with a unique booking-and-seat key. A late or repeated response cannot issue another ticket. The late-payment refund branch is covered by Saga unit tests; the successful and failed-payment branches were verified against PostgreSQL and Kafka.
