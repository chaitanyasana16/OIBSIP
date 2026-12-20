-- MySQL 8 Setup Script for Digital Library Management System
CREATE DATABASE IF NOT EXISTS digital_library
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'library_user'@'localhost' IDENTIFIED BY 'ChangeMe@123';
GRANT ALL PRIVILEGES ON digital_library.* TO 'library_user'@'localhost';
FLUSH PRIVILEGES;
