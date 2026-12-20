# Task 1 — Online Reservation System

Task 1 includes **two complete implementations** with the same **25 major stations**, **27 bidirectional trains**, **route timings**, **login lockout**, **strict validation**, **10-digit PNR generation**, and **confirmed cancellation** flow:

1. **Java 17 + Swing + SQLite Desktop App** (`online-reservation-system/`)
2. **HTML5 + CSS3 + JavaScript Web App** (`index.html`, `styles.css`, `app.js`)

Demo credentials for both: **`admin`** / **`Admin@123`**

---

## 1. Java 17 + Swing + SQLite Desktop App

Located in [`online-reservation-system/`](./online-reservation-system/).

### Build & Run
```powershell
cd "c:\Users\chait\Downloads\OIBSIP\Java-Task1-OnlineReservationSystem\online-reservation-system"
java -jar target\online-reservation-system-1.0.0.jar
```

To rebuild from source:
```powershell
mvn clean package
```

See [`online-reservation-system/README.md`](./online-reservation-system/README.md) for architecture, seeded trains, and sample test PNR flow.

---

## 2. Browser Web App (Full Feature Parity)

Open [`index.html`](./index.html) directly in any modern browser.

### Included Features
- **Login Screen** with generic error message and 10-second lockout after 3 consecutive failed attempts.
- **Book Ticket Tab** with:
  - 25 stations and 27 trains with scheduled departure/arrival timings (`Same day` / `Day +N`).
  - Clickable **Available Trains & Timings** table that auto-fills Train Number, Train Name, and Timing.
  - Centralised validation collecting all errors together and focusing the first invalid field.
  - Unique 10-digit PNR generation using `crypto.getRandomValues` and `localStorage` persistence.
- **Cancel Ticket Tab** with PNR fetch, read-only details card, **Confirm Cancellation** enabled only after a valid fetch, confirmation prompt, deletion, and re-fetch handling.
- **Logout** button and status bar displaying the logged-in user.

## Screenshot
![Reservation form](screenshots/reservation-form.svg)
