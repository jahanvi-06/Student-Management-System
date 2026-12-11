-- One-time setup for a locally installed MySQL (not needed with docker compose). Run as root.
-- Enrollment calls the Student Service, so this sets up both databases. Safe to run again.
CREATE DATABASE IF NOT EXISTS student_db    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS enrollment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'student_user'@'localhost'    IDENTIFIED BY 'student_pass';
CREATE USER IF NOT EXISTS 'enrollment_user'@'localhost' IDENTIFIED BY 'enrollment_pass';
GRANT ALL PRIVILEGES ON student_db.*    TO 'student_user'@'localhost';
GRANT ALL PRIVILEGES ON enrollment_db.* TO 'enrollment_user'@'localhost';
