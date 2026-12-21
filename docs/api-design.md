# HTTP API

Booking and Seat Inventory expose HTTP endpoints. Payment communicates through Kafka and has no public HTTP endpoint in the booking flow. The ports below are the local defaults.

## Booking service

Base URL: `http://localhost:8191`

| Method | Path | Purpose | Success | Error |
| --- | --- | --- | --- | --- |
| `POST` | `/bookings` | Submit a booking request | `202` with the booking | `400` invalid input; `409` idempotency key used for different details |
| `GET` | `/bookings/{id}?customerId={customerId}` | Read the latest booking state | `200` with the booking | `404` booking not found for this customer |
| `GET` | `/bookings/{id}/tickets?customerId={customerId}` | Read issued tickets | `200` with a JSON array | `404` booking not found for this customer |

### Create a booking

`POST /bookings` requires `Content-Type: application/json` and an `Idempotency-Key` header containing a UUID. The header value becomes the booking `id`.

| Body field | Type | Rule |
| --- | --- | --- |
| `customerId` | UUID | Required. The demo customer below has seeded credit. |
| `performanceId` | UUID | Required. |
| `seats` | Array of strings | 1 to 20 distinct codes; each code has 1 to 16 uppercase letters, digits, or `-`. |
| `amountMinor` | Positive integer | Total price in minor units; `10000` USD means $100.00. |
| `currency` | String | Required. The current credit payment flow accepts `USD` only. |

Example header: `Idempotency-Key: 11111111-1111-4111-8111-111111111111`

```json
{
  "customerId": "678ddf77-68ec-4529-bffa-c51721e46b33",
  "performanceId": "00000000-0000-4000-8000-000000000102",
  "seats": ["A12", "A13"],
  "amountMinor": 10000,
  "currency": "USD"
}
```

The service sorts seat codes before storing them. A new request returns `202 Accepted` with a booking in `PENDING_HOLD`:

```json
{
  "id": "11111111-1111-4111-8111-111111111111",
  "customerId": "678ddf77-68ec-4529-bffa-c51721e46b33",
  "performanceId": "00000000-0000-4000-8000-000000000102",
  "seats": ["A12", "A13"],
  "amountMinor": 10000,
  "currency": "USD",
  "status": "PENDING_HOLD",
  "holdExpiresAt": null,
  "reason": null
}
```

| Retry with the same key | Result |
| --- | --- |
| Same booking details | `202` with the current booking; no second booking is created |
| Different booking details | `409 Conflict` |

`202` means the request was accepted for asynchronous processing. Seat Inventory later checks seat availability and compares `amountMinor` and `currency` with its current prices. A mismatch appears as `HOLD_REJECTED` when the booking is read.

### Read a booking

The `GET /bookings/{id}` response has the same fields as the create response. `status`, `holdExpiresAt`, and `reason` reflect the latest processed messages.

| Status | Meaning |
| --- | --- |
| `PENDING_HOLD` | Waiting for Inventory to hold the seats |
| `PENDING_PAYMENT` | All requested seats are held; waiting for Payment |
| `CONFIRMING_SEATS` | Payment succeeded; waiting for Inventory to confirm the seats |
| `CONFIRMED` | Seats confirmed and tickets issued |
| `HOLD_REJECTED` | Inventory rejected the seat selection or price |
| `HOLD_EXPIRED` | The seat hold expired |
| `RELEASING_SEATS` | Payment failed; seat release is in progress |
| `PAYMENT_FAILED` | Payment failed and the seats were released |
| `REFUND_PENDING` | A paid hold could not be confirmed; cancellation is in progress |
| `REFUNDED`, `REFUND_FAILED` | Payment cancellation succeeded or failed |

### Read tickets

`GET /bookings/{id}/tickets?customerId={customerId}` returns an empty array until tickets are issued. Once the booking is `CONFIRMED`, it returns one ticket per seat.

| Ticket field | Meaning |
| --- | --- |
| `id` | Ticket UUID |
| `bookingId` | Booking UUID |
| `performanceId` | Performance UUID |
| `seatCode` | Assigned seat code |
| `issuedAt` | Ticket issue time |

`customerId` is a caller-supplied identifier in this API, not an authentication mechanism. Both GET endpoints return `404` if the booking does not belong to the supplied customer ID.

## Seat Inventory service

Base URL: `http://localhost:8192`

| Method | Path | Purpose | Success | Error |
| --- | --- | --- | --- | --- |
| `GET` | `/performances/{id}` | Read performance details, seat prices, and live seat states | `200` with the performance | `404` performance not found |

| Response field | Meaning |
| --- | --- |
| `id`, `eventId` | Performance and event UUIDs |
| `eventTitle`, `startsAt`, `currency` | Event title, performance time, and price currency |
| `seats` | Array of seats, each with `code`, `priceMinor`, and `state` |

| Seat state | Meaning |
| --- | --- |
| `AVAILABLE` | Can be requested |
| `HELD` | Temporarily reserved by a booking |
| `BOOKED` | Confirmed for a booking |

The local demo performance is `00000000-0000-4000-8000-000000000102`. It starts with seats `A12` and `A13`, each priced at 5,000 minor units. See [local verification](local-verification.md) for setup.
