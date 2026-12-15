# HTTP API

Inventory defaults to port `8192`. Booking defaults to `8191`. The local API accepts a caller-supplied customer UUID.

| Method and path | Contract |
| --- | --- |
| `GET /performances/{id}` | Returns performance details, prices, and live seat states, or `404` |
| `POST /bookings` | Requires a UUID `Idempotency-Key`. Returns `202` and a booking ID. A conflicting reuse of the key returns `409` |
| `GET /bookings/{id}?customerId={customerId}` | Returns the booking state, reason, and hold expiry, or `404` |

Example booking for the local demo performance. Amounts are in minor units.

```json
{
  "customerId": "678ddf77-68ec-4529-bffa-c51721e46b33",
  "performanceId": "00000000-0000-4000-8000-000000000102",
  "seats": ["A12", "A13"],
  "amountMinor": 10000,
  "currency": "USD"
}
```

A new booking starts in `PENDING_HOLD`. A seat or quote conflict appears asynchronously as `HOLD_REJECTED`. See [local verification](local-verification.md) for the demo setup.
