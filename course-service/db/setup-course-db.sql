-- One-time setup for a locally installed MySQL (not needed with docker compose). Run as root.
CREATE DATABASE IF NOT EXISTS course_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'course_user'@'localhost' IDENTIFIED BY 'course_pass';
GRANT ALL PRIVILEGES ON course_db.* TO 'course_user'@'localhost';
