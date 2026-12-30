# High-Concurrency APIs with Java 25 Virtual Threads & Spring Boot 4

Companion workshop codebase demonstrating high-concurrency API design with **Java 25**, **Spring Boot 4.0.0**, finalized **Scoped Values (JEP 506)**, **`Semaphore` bulkheads**, and **ArchUnit 1.4.1** architectural governance.

## Architecture Overview

- `api/OrderAggregationController`: REST endpoints (`GET /api/orders/{orderId}/summary`, `GET /api/orders/metrics`) running on Spring Boot 4 virtual threads (`spring.threads.virtual.enabled=true`).
- `context/RequestScope`: Finalized Java 25 `ScopedValue<RequestContext>` propagation (zero `ThreadLocal` usage).
- `service/BulkheadExecutor`: Bounded `Semaphore` concurrency guard (`app.concurrency.max-downstream-permits=32`) with acquisition timeout and HTTP `503 ProblemDetail` backpressure via `ApiExceptionHandler`.
- `service/OrderAggregationService` & `DownstreamGateway`: Virtual-thread fan-out (`inventory`, `pricing`, `fraud`) propagating `ScopedValue` context across child tasks.

## Prerequisites

- JDK 25+ (tested on Corretto / Temurin 25+)
- Maven 3.9+ (or included `./mvnw`)
- Docker (optional, for containerized execution)

## Build & Verify Locally

```bash
./mvnw clean verify
```

Or using system Maven:

```bash
mvn -B -ntp clean verify
```

## Run Locally

```bash
./mvnw spring-boot:run
```

Test the API endpoints:

```bash
curl -H "X-Tenant-Id: finbank-dz" -H "X-Client-Tier: enterprise" http://localhost:8080/api/orders/ORD-1001/summary
curl http://localhost:8080/api/orders/metrics
```

## Run with Docker

```bash
docker build -t high-concurrency-virtual-threads .
docker run --rm -p 8080:8080 high-concurrency-virtual-threads
```
