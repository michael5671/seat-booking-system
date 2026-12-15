# Seat Booking System

A backend for assigned-seat event tickets. Booking and Seat Inventory implement atomic multi-seat holds, expiry, and rebooking. Payment is present as a separate service. Joining it to the ticket Saga and issuing tickets are planned.

**Stack** · Java 27, Spring Boot, Spring Data JPA, Hibernate, PostgreSQL, Kafka, Avro, Schema Registry, Maven, Docker Compose, JUnit, Mockito.

## Architecture

![Implemented architecture](docs/diagrams/implemented-architecture.svg)

[Standalone HTML](docs/diagrams/implemented-architecture.html) · [SVG](docs/diagrams/implemented-architecture.svg)

| Service | Responsibility |
| --- | --- |
| Booking | Accepts idempotent booking requests, publishes seat commands, and exposes the outcome |
| Seat Inventory | Owns performance data, seat allocations, hold expiry, and the catalog read model |
| Payment | Owns its payment and credit data and uses the existing order-based Kafka contract |

Each service owns its PostgreSQL database. REST and Kafka adapters call input ports. Use cases depend on domain rules and output ports. Spring Data JPA adapters implement persistence ports and the container wires the modules.

```mermaid
flowchart LR
    HTTP["REST adapter"] --> UseCase["Application service"]
    Kafka["Kafka adapter"] --> UseCase
    JPA["JPA adapter"] --> UseCase
    UseCase --> Domain["Domain core"]
```

The arrows show code dependencies. Booking and Inventory publish through their own transactional outboxes. Inventory uses a materialized catalog projection with live seat state for reads. Writes lock the authoritative seat rows.

## Design and verification

- [Requirements](docs/system-design.md) · [HTTP API](docs/api-design.md) · [PostgreSQL model](docs/data-model.md)
- [Seat-hold flow](docs/seat-holds.md) · [Planned Payment Saga](docs/payment-saga.md)
- [Local setup and tests](docs/local-verification.md) · [Load test plan](docs/load-test-plan.md)
