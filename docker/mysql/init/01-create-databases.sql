-- Runs once, on the first start of the MySQL container (empty data volume).
-- Database-per-service: each service owns its schema and has a user that can only access it.

CREATE DATABASE IF NOT EXISTS student_db      CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS course_db       CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS enrollment_db   CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'student_user'@'%'      IDENTIFIED BY 'student_pass';
CREATE USER IF NOT EXISTS 'course_user'@'%'       IDENTIFIED BY 'course_pass';
CREATE USER IF NOT EXISTS 'enrollment_user'@'%'   IDENTIFIED BY 'enrollment_pass';
CREATE USER IF NOT EXISTS 'notification_user'@'%' IDENTIFIED BY 'notification_pass';

GRANT ALL PRIVILEGES ON student_db.*      TO 'student_user'@'%';
GRANT ALL PRIVILEGES ON course_db.*       TO 'course_user'@'%';
GRANT ALL PRIVILEGES ON enrollment_db.*   TO 'enrollment_user'@'%';
GRANT ALL PRIVILEGES ON notification_db.* TO 'notification_user'@'%';

FLUSH PRIVILEGES;
