# Integration test report (8 December 2026)

Environment: Windows 11, Java 21, locally installed MySQL 8.0, the bundled local Kafka (no Docker), under 4 GB RAM.

## Results

| Area | How it was checked | Result |
|------|--------------------|--------|
| Automated tests | `mvnw clean package`: gateway 7, student 20, course 19, enrollment 12, notification 2 (H2 and embedded Kafka) | 60 / 60 pass |
| Student, course and enrollment CRUD | Complete Postman collection through the gateway (Newman) | pass |
| Kafka publish and consume, notification, status update | Collection waits for `PENDING` to become `CONFIRMED`, then checks the notification | pass |
| Gateway routing | Collection folder 1; every other request also goes through port 8080 | pass |
| Database independence | Each service user lists and reads only its own database; the other three are denied; no cross-database foreign keys | pass |
| notification-service down | Enrollment accepted as `PENDING`, gateway returns 503 for notifications, confirmed after restart with one notification | pass |
| student-service down | Enrollment and student requests return 503, courses keep working | pass |
| Kafka down and restarted (twice) | Enrollment accepted, confirmed after restart with one notification | pass after fix |
| Duplicate message | The same event published twice: one notification, result applied once | pass |

Not tested: `docker compose` (Docker is not available on this machine), load, and the Postman desktop app (the collection was run with Newman).

## Problems found and fixed

1. **Enrollments stayed `PENDING` after Kafka restarted.** The local broker started empty each time, so the topics were gone. It now keeps its data in `~/.sms-local-kafka`.
2. **First requests could return 504.** Eight Java processes without memory limits left 53 MB free, and services took about 2 minutes to start. `start-all.ps1` now limits memory and starts one service at a time.
3. **No local setup for `notification_db`.** Added `db/setup-local-mysql.sql` covering all four databases.

## Known limits

- Cancelling an enrollment before Notification Service has processed it still produces a "confirmed" notification. The status stays `CANCELLED`.
- Notifications are saved and logged, not emailed.
- Every processed enrollment is confirmed: there is no rejection rule.
- Deleting a student or course leaves its enrollments in place.
- Dead-lettered messages must be inspected and replayed by hand.
- No authentication.
