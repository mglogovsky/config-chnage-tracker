# Configuration Change Monitoring Dashboard

A Spring Boot application that receives and displays critical configuration change notifications.

## Features

- Receives notifications via REST API
- Stores in H2 database
- Thymeleaf dashboard with auto-refresh (5 seconds)
- Displays: config key, change type, criticality, value changes, timestamps

## Running

```bash
./mvnw spring-boot:run
```

Runs on port **8081**

## Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/` | GET | Dashboard UI |
| `/api/notifications` | GET | List all notifications (JSON) |
| `/api/notifications` | POST | Receive new notification |
| `/h2-console` | GET | Database console |

## Dashboard Preview

The dashboard shows:
- Total notification count
- Auto-refresh indicator
- Table with all critical changes
- Color-coded badges for criticality and change type
