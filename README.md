# Student Management System — Microservices

Java 21 · Spring Boot 4.2 · Spring Cloud 2026.0 (Gateway) · Maven · MySQL 8.4 · Apache Kafka 4.3 (KRaft)

## Architecture

```
Client ──HTTP──▶ API Gateway :8080
                   │
                   ├─ /api/students/**      ──▶ Student Service      :8081 ──▶ student_db
                   ├─ /api/courses/**       ──▶ Course Service       :8082 ──▶ course_db
                   ├─ /api/enrollments/**   ──▶ Enrollment Service   :8083 ──▶ enrollment_db
                   └─ /api/notifications/** ──▶ Notification Service :8084 ──▶ notification_db

Enrollment Service ──REST──▶ Student / Course Service      (check the student and course exist)
Enrollment Service ──publish──▶ Kafka topic "enrollment-events" ──consume──▶ Notification Service

Locally there is one MySQL server with one database and one user per service.
```

- **Database per service**: each service has its own schema and a MySQL user that can only access it. No service reads another service's tables.
- **Synchronous calls** (REST via `RestClient`) only where an immediate answer is needed: the enrollment service checks that the student and course exist.
- **Asynchronous events** (Kafka) for side effects: enrollment publishes `EnrollmentCreatedEvent`s; notification consumes them and reports the result back. Messages are keyed by `studentId`, so one student's events stay in order.
- **No shared code library**: each service keeps its own copy of the event record, so services build and deploy independently. Only the JSON shape is shared.

## Services & ports

| Service              | Port | Database          | DB user / password                     | Gateway route           |
|----------------------|------|-------------------|----------------------------------------|-------------------------|
| api-gateway          | 8080 | –                 | –                                      | –                       |
| student-service      | 8081 | `student_db`      | `student_user` / `student_pass`        | `/api/students/**`      |
| course-service       | 8082 | `course_db`       | `course_user` / `course_pass`          | `/api/courses/**`       |
| enrollment-service   | 8083 | `enrollment_db`   | `enrollment_user` / `enrollment_pass`  | `/api/enrollments/**`   |
| notification-service | 8084 | `notification_db` | `notification_user` / `notification_pass` | `/api/notifications/**` |

The gateway strips the `/api` prefix (`StripPrefix=1`): `GET localhost:8080/api/students/1` is forwarded to `GET localhost:8081/students/1`. It also sends `X-Forwarded-*` headers, so links the services build (such as the `Location` header) point back to the gateway.

## API Gateway

All clients use `http://localhost:8080/api/...`: `students`, `courses`, `enrollments` and `notifications`. Service URLs come from `STUDENT_SERVICE_URL`, `COURSE_SERVICE_URL`, `ENROLLMENT_SERVICE_URL` and `NOTIFICATION_SERVICE_URL`.

Errors from a service pass through unchanged. The gateway answers in the same JSON shape for its own errors: 404 no matching route, 503 service unreachable, 504 no response within 15 s, 502 broken response. It also logs one line per request and applies CORS (`CORS_ALLOWED_ORIGINS`).

There is no authentication, and the service ports stay open on this machine: the gateway is the intended entry point, not an enforced one.

All Postman collections in `postman/` call the gateway, so start it along with the services. `./mvnw -pl api-gateway test` runs 7 routing and error tests.

## Student Service API

Base path: `/students` (port 8081), or `/api/students` through the gateway (port 8080).

| Method | Path             | Success          | Errors |
|--------|------------------|------------------|--------|
| POST   | `/students`      | 201 + `Location` | 400 validation / bad JSON, 409 duplicate email, 415 wrong content type |
| GET    | `/students`      | 200 (list, ordered by id) | – |
| GET    | `/students/{id}` | 200              | 400 non-numeric id, 404 not found |
| PUT    | `/students/{id}` | 200 (full update, every field required) | 400, 404, 409 |
| DELETE | `/students/{id}` | 200              | 404 |

Request body (POST / PUT):

```json
{ "name": "Alice Smith", "email": "alice@uni.edu", "phone": "+919876543210", "department": "Computer Science", "year": 2 }
```

| Field        | Rule |
|--------------|------|
| `name`       | required, 2–100 characters |
| `email`      | required, valid email, max 150, unique (case-insensitive; stored in lower case) |
| `phone`      | required, 10–15 digits, optional leading `+` |
| `department` | required, max 100 characters |
| `year`       | required, 1–5 |

Successful response:

```json
{ "success": true, "message": "Student created successfully",
  "data": { "studentId": 1, "name": "Alice Smith", "email": "alice@uni.edu", "phone": "+919876543210",
            "department": "Computer Science", "year": 2,
            "createdAt": "2026-12-07T19:32:33.806Z", "updatedAt": "2026-12-07T19:32:33.806Z" },
  "timestamp": "2026-12-07T19:32:33.810Z" }
```

Error response (`fieldErrors` appears only for validation errors):

```json
{ "success": false, "status": 400, "error": "Bad Request", "message": "Validation failed", "path": "/students",
  "fieldErrors": { "email": "Email must be a valid email address", "year": "Year must be between 1 and 5" },
  "timestamp": "2026-12-07T19:32:34.361Z" }
```

Code layout (`student-service/src/main/java/com/sms/student`): `controller/StudentController` → `service/StudentService` → `repository/StudentRepository` → `entity/Student`, with `dto/` (request, response, envelopes), `mapper/StudentMapper` and `exception/GlobalExceptionHandler`.

Testing:

```bash
./mvnw -pl student-service test                             # 20 integration tests (MockMvc + in-memory H2)
./mvnw -pl student-service test-compile spring-boot:test-run   # run the service on H2, no MySQL needed
```

## Course Service API

Base path: `/courses` (port 8082), or `/api/courses` through the gateway. Response envelopes are the same as the Student Service's.

| Method | Path            | Success          | Errors |
|--------|-----------------|------------------|--------|
| POST   | `/courses`      | 201 + `Location` | 400 validation / bad JSON, 409 duplicate course code, 415 wrong content type |
| GET    | `/courses`      | 200 (list, ordered by id) | – |
| GET    | `/courses/{id}` | 200              | 400 non-numeric id, 404 not found |
| PUT    | `/courses/{id}` | 200 (full update) | 400, 404, 409 |
| DELETE | `/courses/{id}` | 200              | 404 |

```json
{ "courseName": "Algorithms", "courseCode": "CS201", "description": "Design and analysis", "credits": 4 }
```

| Field         | Rule |
|---------------|------|
| `courseName`  | required, 2–150 characters |
| `courseCode`  | required, 2–20 letters, digits or hyphens, unique (case-insensitive; stored in upper case) |
| `description` | optional, max 1000 characters |
| `credits`     | required, whole number 1–10 |

Using a locally installed MySQL instead of Docker, create the database once (asks for the root password):

```bash
mysql -u root -p -e "source course-service/db/setup-course-db.sql"
```

Testing:

```bash
./mvnw -pl course-service test                                 # 19 integration tests (MockMvc + in-memory H2)
./mvnw -pl course-service test-compile spring-boot:test-run    # run on H2, no MySQL needed
```

With the gateway and service running, import `postman/course-service.postman_collection.json` into Postman and run the collection, or use `npx newman run postman/course-service.postman_collection.json`.

## Enrollment Service API

Base path: `/enrollments` (port 8083), or `/api/enrollments` through the gateway. The Student and Course services must be running to create an enrollment.

| Method | Path                | Body | Success | Errors |
|--------|---------------------|------|---------|--------|
| POST   | `/enrollments`      | `{"studentId":1,"courseId":2}` | 201, status `PENDING` | 400, 409 already enrolled, 422 unknown student or course, 503 a service is unreachable |
| GET    | `/enrollments` (optional `?studentId=` `&courseId=`) | – | 200 | 400 |
| GET    | `/enrollments/{id}` | – | 200 | 404 |
| PUT    | `/enrollments/{id}` | `{"status":"CONFIRMED"}` | 200 | 400, 404, 409 change not allowed |
| DELETE | `/enrollments/{id}` | – | 200, status `CANCELLED` (the record is kept) | 404, 409 already cancelled or rejected |

Status changes: `PENDING` → `CONFIRMED`, `REJECTED` or `CANCELLED`; `CONFIRMED` → `CANCELLED`; `REJECTED` and `CANCELLED` are final. A student can have only one `PENDING` or `CONFIRMED` enrollment per course.

New enrollments are confirmed asynchronously: see [Kafka event flow](#kafka-event-flow).

With a locally installed MySQL, create the databases once as root with `enrollment-service/db/setup-local-mysql.sql`.

Testing: `./mvnw -pl enrollment-service test` runs 12 tests (H2, a stub for the other services, embedded Kafka). `postman/enrollment-service.postman_collection.json` needs Kafka, the gateway and all four services running.

Notification Service (port 8084) is read-only: `GET /notifications` (optional `?studentId=`) and `GET /notifications/{id}`.

| Infrastructure | Host port | Notes |
|----------------|-----------|-------|
| MySQL 8.4      | 3306      | root / `root` |
| Kafka (KRaft)  | 9092      | inside Docker: `kafka:29092` |
| Kafka UI       | 8090      | http://localhost:8090 |

## Folder structure

```
.
├── docker-compose.yml               # MySQL + Kafka + Kafka UI for local dev
├── docker/mysql/init/               # creates the 4 databases + users on first start
├── pom.xml                          # aggregator only (build everything at once)
├── mvnw, mvnw.cmd, .mvn/            # Maven wrapper (no local Maven install needed)
├── api-gateway/
│   └── src/main/java/com/sms/gateway/{config}
├── student-service/
│   └── src/main/java/com/sms/student/
│       ├── controller/  service/  repository/  entity/
│       └── dto/  mapper/  exception/  config/
├── course-service/                  # same layout, package com.sms.course
├── enrollment-service/              # + client/ (REST clients), event/, messaging/ (Kafka producer)
└── notification-service/            # + event/, messaging/ (Kafka consumer)
```

Each service has its own `pom.xml` (parent `spring-boot-starter-parent`) and `src/main/resources/application.yml`.

## Running the whole application

Needs JDK 21 and MySQL 8 on `localhost:3306`. About 4 GB of RAM is enough.

**1. Databases (once).** With a locally installed MySQL, run `db/setup-local-mysql.sql` as root, for example in MySQL Workbench. With Docker instead, `docker compose up -d` creates the databases and also starts Kafka.

**2. Start everything** (PowerShell, from the project folder):

```powershell
powershell -ExecutionPolicy Bypass -File .\start-all.ps1
```

This builds, then starts Kafka (unless something already listens on 9092), the four services and the gateway in the background. It takes a few minutes. Logs are in `logs\`. Add `-SkipBuild` to reuse the last build.

**3. Test.** Import `postman/student-management-system.postman_collection.json` into Postman and run it, or:

```bash
npx newman run postman/student-management-system.postman_collection.json
```

**4. Stop** (MySQL keeps running):

```powershell
powershell -ExecutionPolicy Bypass -File .\stop-all.ps1
```

Sample requests and responses: [docs/API-SAMPLES.md](docs/API-SAMPLES.md). Test report: [docs/TESTING.md](docs/TESTING.md).

### Running services one at a time


Prerequisites: JDK 21 and Docker Desktop. Maven is optional: use `mvnw` / `mvnw.cmd`.

```bash
# 1. Start the infrastructure
docker compose up -d
docker compose ps            # wait until mysql and kafka are "healthy"

# 2. Build everything
./mvnw clean package         # Windows: .\mvnw.cmd clean package

# 3. Run each service (one terminal each), or run the *Application classes from your IDE
./mvnw -pl student-service spring-boot:run
./mvnw -pl course-service spring-boot:run
./mvnw -pl enrollment-service spring-boot:run
./mvnw -pl notification-service spring-boot:run
./mvnw -pl api-gateway spring-boot:run
```

Check that the services are up:

- `http://localhost:808{0..4}/actuator/health`
- `http://localhost:8080/actuator/gateway/routes` shows the gateway's routes

### Configuration via environment variables

Every connection setting has a local default and can be overridden without code changes:

| Variable | Used by | Default |
|----------|---------|---------|
| `SERVER_PORT` | all | see table above |
| `DB_HOST`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD` | DB services | `localhost`, `3306`, per-service user |
| `JPA_DDL_AUTO` | DB services | `update` |
| `KAFKA_BOOTSTRAP_SERVERS` | enrollment, notification | `localhost:9092` |
| `STUDENT_SERVICE_URL`, `COURSE_SERVICE_URL` | enrollment, gateway | `http://localhost:8081`, `:8082` |
| `ENROLLMENT_SERVICE_URL`, `NOTIFICATION_SERVICE_URL` | gateway | `http://localhost:8083`, `:8084` |
| `CORS_ALLOWED_ORIGINS` | gateway | `http://localhost:*` |

If port 3306 is already used by a local MySQL, set `MYSQL_PORT=3307` in `.env` (copy from `.env.example`) and run the services with `DB_PORT=3307`.

### Resetting the databases

The init SQL runs only when the MySQL volume is empty. To start over: `docker compose down -v && docker compose up -d`.

## Kafka event flow

```
Client ─POST /enrollments─▶ Enrollment Service ──REST──▶ Student / Course Service (exist?)
                              │ one transaction: enrollment (PENDING) + outbox_events row
Client ◀─201 PENDING──────────┘
                            outbox relay (every 1 s)
                              ▼
                      [enrollment-events]  EnrollmentCreatedEvent
                              ▼
                      Notification Service (group notification-service)
                              │ saves the confirmation notification
                              ▼
                      [enrollment-status-events]  EnrollmentStatusEvent (CONFIRMED)
                              ▼
                      Enrollment Service (group enrollment-service): PENDING -> CONFIRMED
```

| Topic                      | Producer             | Consumer group         | Dead-letter topic              |
|----------------------------|----------------------|------------------------|--------------------------------|
| `enrollment-events`        | enrollment-service   | `notification-service` | `enrollment-events.DLT`        |
| `enrollment-status-events` | notification-service | `enrollment-service`   | `enrollment-status-events.DLT` |

Topics have 3 partitions, and the message key is `studentId`, so one student's events stay in order. The services create the topics themselves.

```json
{ "eventId": "6f1c…", "enrollmentId": 1, "studentId": 7, "courseId": 9, "occurredAt": "2026-12-08T10:00:00Z" }
{ "eventId": "result-6f1c…", "enrollmentId": 1, "status": "CONFIRMED", "reason": null, "occurredAt": "2026-12-08T10:00:01Z" }
```

**No lost events.** The event is saved with the enrollment (transactional outbox). If Kafka is down, the request still succeeds and the relay sends the event later. Producers use `acks=all` and idempotence.

**No repeated effects.** Kafka delivers at least once, so a message can arrive twice. Offsets are committed only after processing, and:
- notification-service has a unique `event_id` on `notifications`;
- enrollment-service records handled ids in `processed_events`, in the same transaction as the status change;
- only a `PENDING` enrollment changes, so a late result never overrides a cancellation.

**Errors.** A failing message is retried 3 times, 1 s apart, then moved to the dead-letter topic. Invalid JSON, missing fields and unknown enrollment ids go there immediately. Nothing consumes the dead-letter topics: inspect them and replay by hand. An enrollment whose message ends up there stays `PENDING`.

**Limits.** The notification is only saved and logged (no email or SMS). Processing always answers `CONFIRMED`, because no rejection rule is defined; the enrollment side already handles `REJECTED`. Cancelling publishes no event. Run one enrollment-service instance, or two relays may send the same row (consumers would ignore the copy).

### Running Kafka without Docker

```bash
./mvnw -pl enrollment-service test-compile spring-boot:test-run -Dspring-boot.run.main-class=com.sms.enrollment.LocalKafkaBroker
```

It listens on `localhost:9092` and keeps its data in `~/.sms-local-kafka` (delete that folder to start empty). Start it before the services.

## Next steps

- Real notification delivery (email/SMS) and a rule for rejecting enrollments
- Flyway migrations (then set `JPA_DDL_AUTO=validate`)
- Global exception handlers, a way to replay dead-lettered messages
- Service discovery (Eureka) / config server, gateway auth (OAuth2/JWT), Dockerfiles for the services
