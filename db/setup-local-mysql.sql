-- One-time setup of all four databases for a locally installed MySQL (docker compose does this itself).
-- Run as root. Safe to run again.

CREATE DATABASE IF NOT EXISTS student_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'student_user'@'localhost' IDENTIFIED BY 'student_pass';
GRANT ALL PRIVILEGES ON student_db.* TO 'student_user'@'localhost';

CREATE DATABASE IF NOT EXISTS course_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'course_user'@'localhost' IDENTIFIED BY 'course_pass';
GRANT ALL PRIVILEGES ON course_db.* TO 'course_user'@'localhost';

CREATE DATABASE IF NOT EXISTS enrollment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'enrollment_user'@'localhost' IDENTIFIED BY 'enrollment_pass';
GRANT ALL PRIVILEGES ON enrollment_db.* TO 'enrollment_user'@'localhost';

CREATE DATABASE IF NOT EXISTS notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'notification_user'@'localhost' IDENTIFIED BY 'notification_pass';
GRANT ALL PRIVILEGES ON notification_db.* TO 'notification_user'@'localhost';
