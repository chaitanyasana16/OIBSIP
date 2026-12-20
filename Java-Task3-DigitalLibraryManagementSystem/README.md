# Task 3 — Digital Library Management System

Completed **Spring Boot 3 + Thymeleaf + Spring Security 6 + JPA (H2 / MySQL 8)** Digital Library Management System with separate **ADMIN** and **USER** roles.

## Main Implementation
Located in [`digital-library/`](./digital-library/).

```powershell
cd "c:\Users\chait\Downloads\OIBSIP\Java-Task3-DigitalLibraryManagementSystem\digital-library"
mvn clean package
java -jar target\library.jar
```
Open **http://localhost:8080** — demo logins: `admin / Admin@123`, `member1 / Member@123`, `member2 / Member@123`.

See [`digital-library/README.md`](./digital-library/README.md) for MySQL profile setup, configuration properties, and end-to-end demo script.

## Screenshot
![Digital library](screenshots/library-dashboard.svg)
