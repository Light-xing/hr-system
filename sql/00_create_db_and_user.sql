-- 用 root 执行一次：mysql -uroot -p -h127.0.0.1 --default-character-set=utf8mb4 < sql/00_create_db_and_user.sql
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS hr_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
-- my.ini 只绑定 127.0.0.1，JDBC 也连 127.0.0.1；另建 localhost 账号方便命令行登录
CREATE USER IF NOT EXISTS 'hr_app'@'127.0.0.1' IDENTIFIED BY 'HrApp_2026';
CREATE USER IF NOT EXISTS 'hr_app'@'localhost' IDENTIFIED BY 'HrApp_2026';
GRANT ALL PRIVILEGES ON hr_system.* TO 'hr_app'@'127.0.0.1';
GRANT ALL PRIVILEGES ON hr_system.* TO 'hr_app'@'localhost';
FLUSH PRIVILEGES;
