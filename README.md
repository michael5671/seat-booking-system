# Seat Booking System

A backend for assigned-seat event tickets. Booking coordinates atomic seat holds, credit payment, seat confirmation, and ticket issuance through a Kafka Saga. Failed payments release held seats.

**Stack** · Java 27, Spring Boot, Spring Data JPA, Hibernate, PostgreSQL, Kafka, Avro, Schema Registry, Maven, Docker Compose, JUnit, Mockito.

## Architecture

![Implemented architecture](docs/diagrams/implemented-architecture.svg)

[Open diagram (HTML)](docs/diagrams/implemented-architecture.html) · [Download SVG](docs/diagrams/implemented-architecture.svg)

| Service | Responsibility |
| --- | --- |
| Booking | Accepts idempotent requests, coordinates the Saga, and issues tickets after seat confirmation |
| Seat Inventory | Owns performance data, seat allocations, hold expiry, and the catalog read model |
| Payment | Processes booking payment and cancellation requests against its credit ledger |

Each service owns its PostgreSQL database. REST and Kafka adapters call input ports. Use cases depend on domain rules and output ports. Spring Data JPA adapters implement persistence ports and the container wires the modules.

Each service publishes through a transactional outbox. Booking and Inventory use a scheduler by default; PostgreSQL CDC can be enabled instead. Payment publishes responses with its outbox scheduler. Inventory reads its materialized catalog projection with live seat state and locks authoritative seat rows for writes. [Booking coordinates Payment and Seat Inventory](docs/payment-saga.md) by booking ID.

## Design and verification

- [Requirements](docs/system-design.md) · [HTTP API](docs/api-design.md) · [PostgreSQL model](docs/data-model.md)
- [Seat-hold flow](docs/seat-holds.md) · [Payment Saga](docs/payment-saga.md)
- [Local setup and tests](docs/local-verification.md) · [Load test plan](docs/load-test-plan.md)
