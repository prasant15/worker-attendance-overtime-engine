# Worker Attendance & Overtime Settlement Engine

Backend feature for a construction company to track site-worker attendance, active on-site workers, overtime calculation, and monthly overtime settlement.

## Tech stack

- Java 17
- Spring Boot 3
- Spring Web
- Spring Data JPA / Hibernate
- MySQL 8 schema
- Flyway migrations
- Redis for real-time active worker cache
- Spring Security CORS configuration
- Maven

## Main business flow

1. Supervisor creates workers and sites.
2. Worker clocks in at a site.
3. System stores the open attendance row in MySQL and also writes active worker info to Redis with 16-hour TTL.
4. Active worker API reads only from Redis.
5. Worker clocks out.
6. System calculates total hours, overtime hours, overtime payout, 16-hour review flag, and 60-hour monthly overtime cap.
7. Payroll fetches monthly overtime summary.
8. Payroll settles completed months only. Current/future month settlement is blocked.
9. Settlement is atomic: either all entries settle or none settle.
10. SMS notification is sent only after DB commit.

## Run locally

### 1. Start MySQL and Redis

```bash
docker compose up -d
```

### If you already have MySQL installed

Create the database manually:

```sql
CREATE DATABASE labour_attendance;
```

Then update `src/main/resources/application.yml` if your MySQL password is not `root`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/labour_attendance?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
    username: root
    password: your_mysql_password
```

### 2. Run app

```bash
mvn spring-boot:run
```

App runs at:

```text
http://localhost:8080
```

Health check:

```bash
curl http://localhost:8080/actuator/health
```

## Important configuration

### Local config

`src/main/resources/application.yml`

```yaml
DB_URL=jdbc:mysql://localhost:3306/labour_attendance?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=root
DB_PASSWORD=root
REDIS_HOST=localhost
REDIS_PORT=6379
CORS_ALLOWED_ORIGINS=http://localhost:3000
```

### Staging/MySQL config

`src/main/resources/application-staging.yml`

Use environment variables instead of hardcoding DB credentials.

```bash
SPRING_PROFILES_ACTIVE=staging
MYSQL_DB_URL=jdbc:mysql://your-host:3306/labour_attendance?useSSL=true&serverTimezone=UTC
MYSQL_DB_USERNAME=your_user
MYSQL_DB_PASSWORD=your_password
```

## Database design

Flyway migration:

```text
src/main/resources/db/migration/V1__create_attendance_overtime_schema.sql
```

Tables:

- `workers`
- `sites`
- `attendance_logs`
- `overtime_entries`

Database-level rules included:

- Worker phone is unique.
- Worker designation uses allowed values only.
- Wage rate cannot be negative.
- Site name + location is unique.
- Clock-out cannot be earlier than clock-in.
- Attendance/overtime hours cannot be negative.
- Overtime settlement status must be `PENDING` or `SETTLED`.
- MySQL generated-column unique index prevents double clock-in.
- `open_worker_id` becomes worker ID only while the attendance row is open; after clock-out it becomes `NULL`, so old rows do not conflict.

```sql
CREATE UNIQUE INDEX uq_attendance_open_worker
ON attendance_logs(open_worker_id);
```

## API examples

### Create worker

```bash
curl -X POST http://localhost:8080/api/workers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Ramesh Kumar",
    "phone": "9876543210",
    "designation": "MASON",
    "dailyWageRate": 800,
    "active": true
  }'
```

### Create site

```bash
curl -X POST http://localhost:8080/api/sites \
  -H "Content-Type: application/json" \
  -d '{
    "siteName": "Greenfield Phase 2",
    "location": "Bhubaneswar",
    "active": true
  }'
```

### Clock in

```bash
curl -X POST http://localhost:8080/api/attendance/clock-in \
  -H "Content-Type: application/json" \
  -d '{"workerId": 1, "siteId": 1}'
```

### Clock out

```bash
curl -X POST http://localhost:8080/api/attendance/clock-out \
  -H "Content-Type: application/json" \
  -d '{"workerId": 1}'
```

### Active workers from Redis only

```bash
curl http://localhost:8080/api/attendance/active
```

### Attendance history with pagination

```bash
curl "http://localhost:8080/api/attendance/log?workerId=1&from=2026-05-01&to=2026-05-31&page=0&size=20"
```

Response shape:

```json
{
  "content": [],
  "totalElements": 0,
  "totalPages": 0,
  "currentPage": 0,
  "pageSize": 20,
  "last": true
}
```

### Monthly overtime summary

```bash
curl "http://localhost:8080/api/overtime/summary/1?month=2026-05"
```

### Settle overtime

```bash
curl -X POST "http://localhost:8080/api/overtime/settle/1?month=2026-05"
```

Current month settlement is blocked.

## Overtime rules implemented

- Standard shift = 8 hours.
- Anything above 8 hours in one attendance record is overtime.
- First 2 overtime hours = 1.5x hourly wage.
- Beyond 2 overtime hours = 2x hourly wage.
- Hourly wage = daily wage / 8.
- Monthly overtime cap = 60 hours per worker.
- If an attendance record crosses the cap, attendance is still recorded, but overtime entry is capped to remaining monthly hours.
- If total shift exceeds 16 hours, attendance is flagged for review.

Example:

```text
Daily wage = ₹800
Base hourly rate = 800 / 8 = ₹100
Worked = 11 hours
Overtime = 3 hours
First 2 OT hours = 2 * 100 * 1.5 = ₹300
Next 1 OT hour = 1 * 100 * 2 = ₹200
Total OT payout = ₹500
```

## Error response format

```json
{
  "error": "DUPLICATE_CLOCK_IN",
  "message": "Worker is already clocked in at Site: Greenfield Phase 2",
  "timestamp": "2026-05-25T10:30:00Z"
}
```

Status codes:

- `400` validation/business rule failure
- `404` worker/site not found
- `409` duplicate clock-in / already settled / DB constraint conflict
- `500` unexpected server error with safe message

## Ticket fixes included

### LF-201: CORS blocked by frontend

Files:

- `SecurityConfig.java`
- `CorsProperties.java`
- `application.yml`

Fix:

- CORS configured before Spring Security blocks preflight.
- `OPTIONS /**` permitted.
- Allowed origins are externalized with `CORS_ALLOWED_ORIGINS`.

Commit message:

```text
fix(LF-201): configure environment-based CORS before security filter chain
```

### LF-202: App crashes when Redis is unavailable

Files:

- `RedisConfig.java`
- `ActiveWorkerCacheService.java`
- `application.yml`

Fix:

- Redis calls are wrapped with safe fallback logs.
- Cache error handler prevents Redis runtime failure from killing requests.
- Redis health indicator disabled so app health does not fail only because Redis is down.
- Redis timeout is configured.

Commit message:

```text
fix(LF-202): degrade gracefully when Redis cache is unavailable
```

### LF-203: Attendance history slow and returns entire table

Files:

- `AttendanceLogRepository.java`
- `AttendanceService.java`
- `AttendanceController.java`
- `PagedResponse.java`
- `application.yml`

Fix:

- Endpoint uses `Pageable`.
- Returns metadata, not raw list.
- `@EntityGraph` loads worker and site in one query to avoid N+1.
- Global default page size and max page size configured.

Commit message:

```text
fix(LF-203): paginate attendance history and remove N+1 queries
```

### LF-204: Partial settlement and wrong SMS

Files:

- `OvertimeService.java`
- `OvertimeSettledEvent.java`
- `OvertimeNotificationListener.java`
- `SmsNotificationService.java`

Fix:

- Settlement method is one transaction.
- Entries are locked and updated as one batch.
- SMS event is published inside transaction but handled only `AFTER_COMMIT`.
- SMS failure logs retry message and does not rollback settled data.

Commit message:

```text
fix(LF-204): make overtime settlement atomic and send SMS after commit
```

### LF-205: Staging DB connection exhaustion and DB pool freeze

Files:

- `application-staging.yml`
- `OvertimeService.java`
- `OvertimeSummaryReadService.java`
- `MinimumWageClient.java`
- `RestClientConfig.java`

Fix:

- MySQL staging connection setup documented.
- Hikari max lifetime, keepalive, and pool size are staging-specific.
- External API call is made before opening DB transaction.
- RestTemplate has connection/read timeouts.

Commit message:

```text
fix(LF-205): tune staging datasource pool and move external API outside transaction
```

## How to explain this project in interview

Simple explanation:

> I built a backend system for construction site attendance. A worker can clock in and clock out. The system calculates total working hours, overtime hours, overtime amount, and stores monthly settlement data. Active workers are stored in Redis for real-time supervisor view. Payroll can generate monthly overtime summary and settle only completed months. I also fixed production-style issues like CORS, Redis fallback, pagination, N+1 queries, transaction rollback, after-commit SMS, and HikariCP tuning for staging MySQL.

## AI usage note

This codebase was prepared with AI assistance for project scaffolding, boilerplate generation, and ticket-fix planning. The business rules, architecture, and files should be reviewed and understood before submission.
# worker-attendance-overtime-engine
# worker-attendance-overtime-engine
