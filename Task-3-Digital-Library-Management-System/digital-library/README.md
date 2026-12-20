# Digital Library Management System (Spring Boot 3 + Thymeleaf + Spring Security 6)

A complete, runnable **Java 17** Digital Library Management System with separate **ADMIN** and **USER** roles, BCrypt authentication, CSRF protection, ISBN-10/ISBN-13 check-digit validation, FIFO advance reservations with 48-hour holds, overdue fine calculation (`₹5/day`), and full JUnit 5 + Mockito + `@DataJpaTest` + `MockMvc` test coverage.

## Prerequisites

- **JDK 17** or later
- **Apache Maven 3.8+**

## Build & Run

### Dev Profile (Default — H2 file DB, zero setup)
```powershell
cd "c:\Users\chait\Downloads\OIBSIP\Task-3-Digital-Library-Management-System\digital-library"
mvn clean package
java -jar target\library.jar
```
Open **http://localhost:8080** in your browser.

### MySQL 8 Profile
1. Run `src/main/resources/sql/mysql-setup.sql` on your MySQL 8 server.
2. Start with:
```powershell
java -jar target\library.jar --spring.profiles.active=mysql
```
Environment variables supported: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

## Demo Credentials

| Role | Username | Password |
|---|---|---|
| **ADMIN** | `admin` | `Admin@123` |
| **USER** | `member1` | `Member@123` |
| **USER** | `member2` | `Member@123` *(has 1 overdue seeded loan)* |

## Configuration Properties (`application.properties`)

| Property | Default | Description |
|---|---|---|
| `library.loan-days` | `14` | Loan duration in days |
| `library.max-active-loans` | `3` | Maximum active loans per member |
| `library.fine-per-day` | `5` | Overdue fine rate in `₹/day` |
| `library.max-unpaid-fine` | `100` | Maximum unpaid fine total (`₹`) before borrowing is blocked |
| `library.hold-hours` | `48` | Hold window for promoted FIFO `READY` reservations |
| `library.page-size` | `10` | Catalogue pagination size |

## End-to-End Demo Script

1. **Register** a new account at `/register` (e.g., `demo_user` / `Demo@1234`) and sign in.
2. **Search & Browse** at `/books` by category and title/author.
3. **Issue** a book with available copies and view it in **My Loans**.
4. **Reserve** *Introduction to Algorithms* (seeded with `0` available copies) as `member2` to join the FIFO queue.
5. **Return** *Introduction to Algorithms* as `member1` — `member2`'s reservation automatically promotes to **READY** with a 48-hour hold.
6. **Return overdue loan** as `member2` (*Effective Java*, seeded 6 days overdue) to generate a `₹30.00` **UNPAID** fine.
7. Sign in as **`admin` / `Admin@123`**, open **Dashboard** and **Fines**, and click **Mark as Paid**.
