# Task 2 — Number Guessing Game

Completed **Java 17** Number Guessing Game with both a **Swing GUI** and a **Console** interface sharing a single, testable `GameEngine`.

## Main Implementation (Java 17 + Maven + JUnit 5)

Located in [`number-guessing-game/`](./number-guessing-game/).

### Build & Run
```powershell
cd "c:\Users\chait\Downloads\OIBSIP\Java-Task2-NumberGuessingGame\number-guessing-game"
mvn clean package
java -jar target\guessing-game.jar gui      # Swing GUI (default)
java -jar target\guessing-game.jar console  # Console mode
```

### Features
- **Difficulty levels:** Easy (1–50, 10 attempts), Medium (1–100, 7 attempts, default), Hard (1–200, 5 attempts).
- **Hints & feedback:** `Too High!`, `Too Low!`, `Correct!`, plus narrowed-range smart hints showing how many valid numbers remain.
- **Safe validation:** Non-numeric, empty, and out-of-range inputs never crash and never consume an attempt.
- **Scoreboard & stats:** Round summaries (`Round X - guessed in Y attempts`), win rate %, best win, and average winning attempts.
- **Tested:** 10/10 JUnit 5 unit tests covering `GameEngine` and `ScoreBoard`.

See [`number-guessing-game/README.md`](./number-guessing-game/README.md) for the binary-search strategy analysis and sample console session.

---

## Lightweight Browser Preview

The earlier HTML/CSS/JS mockup (`index.html`, `styles.css`, `app.js`) is kept alongside for quick browser preview.

## Screenshot
![Number guessing game](screenshots/guessing-game.svg)
