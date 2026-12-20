# Online Reservation System (Java 17 + Swing + SQLite)

A complete, runnable desktop Online Reservation System built with **Java 17**, **Swing**, **Maven**, and **SQLite** (`org.xerial:sqlite-jdbc:3.55.0.0`). It features a clean layered architecture, JDK-only `PBKDF2WithHmacSHA256` password hashing, parameterised `PreparedStatement` queries, centralised input validation, `SwingWorker` background DB operations, and a **25-station / 27-train** schedule lookup with departure and arrival timings.

## Prerequisites

- **JDK 17** or later (`java -version`)
- **Apache Maven 3.8+** (`mvn -version`)

No external database server is required. On first run, `reservation.db` is created automatically in the working directory and seeded idempotently.

## Build & Run

```powershell
cd "c:\Users\chait\Downloads\OIBSIP\Task-1-Online-Reservation-System\online-reservation-system"
mvn clean package
java -jar target\online-reservation-system-1.0.0.jar
```

Or run the packaged fat JAR directly from any directory:

```powershell
java -jar "c:\Users\chait\Downloads\OIBSIP\Task-1-Online-Reservation-System\online-reservation-system\target\online-reservation-system-1.0.0.jar"
```

## Demo Credentials

| Username | Password |
|---|---|
| `admin` | `Admin@123` |

> Stored in SQLite as a random-salted `PBKDF2WithHmacSHA256` hash (120,000 iterations), verified in constant time via `MessageDigest.isEqual`.

## Key Features

- **Login (`LoginFrame`)** — Generic error message (`"Access Denied: invalid username or password"`), 10-second lockout after 3 consecutive failed attempts, Enter key triggers Login.
- **Main Window (`MainFrame`)** — `JTabbedPane` with **Book Ticket** and **Cancel Ticket**, Logout button, status bar showing the logged-in user, and dynamic default button per tab.
- **Booking (`BookingPanel`)** —
  - 25 major Indian Railways stations (`NDLS`, `MMCT`, `CSMT`, `HWH`, `SDAH`, `MAS`, `SBC`, `HYB`, `SC`, `PNBE`, `BPL`, `ADI`, `PUNE`, `LKO`, `JP`, `CNB`, `NGP`, `BRC`, `KGP`, `VSKP`, `BBS`, `KOAA`, `GHY`, `ASR`, `BSB`).
  - 27 bidirectional trains with realistic multi-stop schedules (`train_schedules` table).
  - Live **Available Trains & Timings** table that updates automatically when Source or Destination changes — click any row to auto-fill Train Number, Train Name, and Timing.
  - Direct Train Number entry also auto-populates Train Name (showing `"Train not found"` in red if unmatched) and route timing.
  - Booking confirmation popup shows PNR, passenger, train no. & name, class, date, source, destination, departure, arrival, and booking timestamp.
- **Cancellation (`CancelPanel`)** — 10-digit PNR Fetch loads read-only details; **Confirm Cancellation** stays disabled until a valid fetch; YES/NO confirmation dialog deletes the row and shows `"Cancelled successfully"`.
- **Centralised Validation (`Validator`)** — Strict `uuuu-MM-dd` (`ResolverStyle.STRICT`), today to +120 days, passenger name letters/spaces (2–50 chars), numeric 3–5 digit existing train no., source ≠ destination, 10-digit PNR. All errors appear together in one dialog and focus moves to the first invalid field.

## Sample Test PNR Flow

1. Launch the app and log in with `admin` / `Admin@123`.
2. On **Book Ticket**, notice `NDLS - New Delhi` → `MMCT - Mumbai Central` is pre-selected and shows available trains (`12904 Golden Temple Mail` and `12952 New Delhi Rajdhani`) with timings.
3. Click train `12952` (`16:55 -> 08:35 (+1d)`) to auto-fill Train Number, Name, and Timing.
4. Enter Passenger Name **`Aarav Sharma`**, Class **`2A`**, Date of Journey (a valid `yyyy-MM-dd` within 120 days from today), and click **Book**.
5. Copy the generated 10-digit **PNR** from the confirmation dialog.
6. Switch to **Cancel Ticket**, paste the PNR, and click **Fetch**. Verify all read-only fields including **Timing** populate and **Confirm Cancellation** becomes enabled.
7. Click **Confirm Cancellation** → choose **No** (record stays intact), then click again → choose **Yes** (shows `"Cancelled successfully"` and clears form).
8. Re-enter the same PNR and click **Fetch** to confirm it reports *"No reservation found"* and keeps **Confirm Cancellation** disabled.
