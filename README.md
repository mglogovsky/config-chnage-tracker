// Feature branch prepared for Technical review from Ohpen Team.



# Configuration Change Tracker

A Spring Boot application that logs, stores, and retrieves configuration changes for domain-specific rules (credit limits, approval policies, etc.) and notifies an external monitoring service of critical changes.

## Overview

This service provides a centralized configuration change tracking system. It enables:
- Recording configuration changes (ADD/UPDATE/DELETE operations)
- Querying changes by time range or change type
- Retrieving specific changes by ID
- Automatic notifications for critical changes
- Full audit trail with correlation IDs for distributed tracing

## Technical Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| Java | 21 | Runtime |
| Spring Boot | 3.4.1 | Framework |
| Spring Data JPA | - | Persistence |
| H2 Database | - | In-memory storage |
| Micrometer Tracing | - | Distributed tracing with correlation IDs |
| Resilience4j | 2.2.0 | Circuit breaker & retry patterns |
| Spring Boot Actuator | - | Health checks & metrics |
| JUnit 5 | - | Testing |

## Features

### Core Features
- **REST API**: Create, List, Get configuration changes
- **Persistence**: H2 in-memory database with JPA
- **Validation**: Jakarta Bean Validation with clear error messages
- **Error Handling**: Global exception handler with consistent error format

### Bonus Features
- **Health Check**: `/actuator/health` endpoint
- **Metrics**: `/actuator/metrics` and `/actuator/prometheus` endpoints
- **Retry Logic**: Exponential backoff retry for external notification calls
- **Circuit Breaker**: Prevents cascading failures when notification service is down
- **Distributed Tracing**: Correlation IDs via Micrometer Tracing (Brave bridge)
- **State Transition Validation**: Prevents invalid operations (e.g., ADD on existing config, UPDATE on non-existent config)

## Getting Started

### Prerequisites
- Java 21 or higher
- Maven 3.8+

### Running the Application

```bash
cd tracker
./mvnw clean package
./mvnw spring-boot:run
```

The application starts at `http://localhost:8080`

### Quick Test

```bash
curl -X POST http://localhost:8080/api/v1/config-changes \
  -H "Content-Type: application/json" \
  -d '{
    "configKey": "credit.limit.max",
    "newValue": "50000",
    "changeType": "ADD",
    "category": "CREDIT_LIMIT",
    "criticality": "HIGH",
    "description": "Set maximum credit limit",
    "changedBy": "admin"
  }'

curl http://localhost:8080/api/v1/config-changes

curl http://localhost:8080/actuator/health
```

## API Reference

### Create Config Change
```http
POST /api/v1/config-changes
Content-Type: application/json

{
  "configKey": "string (required)",
  "newValue": "string (optional)",
  "changeType": "ADD|UPDATE|DELETE (required)",
  "category": "CREDIT_LIMIT|APPROVAL_POLICY|INTEREST_RATE|FEE_STRUCTURE|RISK_PARAMETER|GENERAL (required)",
  "criticality": "LOW|MEDIUM|HIGH|CRITICAL (required)",
  "description": "string (optional)",
  "changedBy": "string (required)"
}
```

Note: `previousValue` is auto-calculated from the latest change record to ensure audit trail integrity.

### Get Change by ID
```http
GET /api/v1/config-changes/{id}
```

### List Changes (with filters)
```http
GET /api/v1/config-changes?changeType=ADD&from=2024-01-01T00:00:00Z&to=2024-12-31T23:59:59Z&page=0&size=20&sortBy=timestamp&sortDir=desc
```

### Actuator Endpoints
```http
GET /actuator/health
GET /actuator/info
GET /actuator/metrics
GET /actuator/prometheus
```

### H2 Console
Access the database console at: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:trackerdb`
- Username: `sa`
- Password: (empty)

## Testing

```bash
./mvnw test
```

## Design Decisions & Trade-offs

### Auto-calculated Previous Value
The `previousValue` field is automatically derived from the latest change record rather than trusting user input. This ensures the audit log is always accurate and cannot be manipulated.

### State Transition Validation
Enforces valid state transitions to prevent data inconsistencies:
- Cannot ADD a config that already exists (use UPDATE instead)
- Cannot UPDATE a config that doesn't exist (use ADD first)
- Cannot DELETE a config that doesn't exist or is already deleted
- CAN ADD a config after it was deleted (recreation)

### Immutable Change Records
Configuration changes are immutable once created. To "undo" a change, create a new change record.

### H2 In-Memory Database
Used for simplicity as per requirements. Data is lost on restart. In production, would use PostgreSQL or similar.

### Simulated External Service
NotificationService simulates external calls. Uses retry with exponential backoff and circuit breaker for resilience.

### Micrometer Tracing
Uses Micrometer Tracing with Brave bridge (the modern standard for Spring Boot 3.x) instead of deprecated Spring Cloud Sleuth.

### Record Types for DTOs
Java records provide immutable, concise DTOs with minimal boilerplate.

### Builder Pattern for Entity
Builder pattern for ConfigChange entity handles multiple optional fields cleanly.

## Assumptions

1. Single instance deployment. Multi-instance would need distributed locking for state transition validation.
2. No authentication implemented. Production would integrate OAuth2/JWT.
3. HIGH and CRITICAL changes trigger notifications.

## Monitoring Dashboard

A separate monitoring application receives notifications for HIGH/CRITICAL changes and displays them on a live dashboard.

### Running Both Apps

**Terminal 1 - Start Monitoring App:**
```bash
cd monitoring
./mvnw spring-boot:run
```

**Terminal 2 - Start Tracker App:**
```bash
./mvnw spring-boot:run
```

**Test the Integration:**
```bash
# Create a CRITICAL change
curl -X POST http://localhost:8080/api/v1/config-changes \
  -H "Content-Type: application/json" \
  -d '{
    "configKey": "risk.score.threshold",
    "newValue": "0.95",
    "changeType": "ADD",
    "category": "RISK_PARAMETER",
    "criticality": "CRITICAL",
    "description": "Critical risk parameter",
    "changedBy": "admin"
  }'

# View on dashboard
open http://localhost:8081
```

## Project Structure

```
src/main/java/com/ohpen/tracker/
├── TrackerApplication.java
├── controller/
│   └── ConfigChangeController.java
├── domain/
│   ├── ChangeType.java
│   ├── ConfigCategory.java
│   ├── ConfigChange.java
│   └── Criticality.java
├── dto/
│   ├── ConfigChangeResponse.java
│   ├── CreateConfigChangeRequest.java
│   ├── ErrorResponse.java
│   └── PagedResponse.java
├── exception/
│   ├── ConfigChangeNotFoundException.java
│   ├── GlobalExceptionHandler.java
│   ├── InvalidStateTransitionException.java
│   └── NotificationFailedException.java
├── repository/
│   └── ConfigChangeRepository.java
└── service/
    ├── ConfigChangeService.java
    └── NotificationService.java
```
