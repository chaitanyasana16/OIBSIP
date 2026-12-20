# Number Guessing Game (Java 17 — Console & Swing GUI)

A clean, layered **Java 17** Number Guessing Game built with Maven and zero runtime third-party libraries. A single UI-independent `GameEngine` powers both the **Swing GUI** and the **Console** interface.

## Prerequisites

- **JDK 17** or later (`java -version`)
- **Apache Maven 3.8+** (`mvn -version`)

## Build & Run

```powershell
cd "c:\Users\chait\Downloads\OIBSIP\Task-2-Number-Guessing-Game\number-guessing-game"
mvn clean package
```

Run in **Swing GUI mode** (default):
```powershell
java -jar target/guessing-game.jar gui
```

Run in **Console mode**:
```powershell
java -jar target/guessing-game.jar console
```

## Game Rules & Difficulty Levels

| Difficulty | Range (inclusive) | Allowed Attempts | Worst-Case Optimal (Binary Search) |
|---|---|---|---|
| **Easy** | 1 – 50 | 10 | **6** (`⌈log₂(50)⌉ = 6`) |
| **Medium** *(default)* | 1 – 100 | 7 | **7** (`⌈log₂(100)⌉ = 7`) |
| **Hard** | 1 – 200 | 5 | **8** (`⌈log₂(200)⌉ = 8`) |

> **Strategy Note:** With optimal binary-search play, Easy (6 needed vs 10 allowed) and Medium (7 needed vs 7 allowed) are **always winnable**. **Hard** gives only **5 attempts** while binary search requires up to **8**, so Hard intentionally combines good strategy with luck and cannot always be won.

## Features

- **Feedback hints:** `Too High!`, `Too Low!`, or `Correct!`
- **Smart narrowed-range hint:** After every wrong guess, displays the updated valid range and how many numbers remain.
- **Guess history:** Tracks all guesses and their hints (`50 -> Too High!`).
- **Safe input validation:** Non-numeric, empty, or out-of-range inputs show a friendly message and **never** consume an attempt.
- **Session scoreboard:** Tracks round number, difficulty, attempts used, secret reveal on loss, win rate %, best win, and average attempts across wins.
- **Injectable `Random`:** Enables deterministic JUnit 5 tests for `GameEngine`.

## Sample Console Session

```text
========================================
       NUMBER GUESSING GAME
========================================
Guess the secret number within the
given attempts. Good luck!

Select difficulty:
  1. Easy (1-50, 10 attempts)
  2. Medium (1-100, 7 attempts) [default]
  3. Hard (1-200, 5 attempts)
Choice (1-3, Enter for Medium): 2

----------------------------------------
New Round (Medium): Guess a number between 1 and 100.
Attempt 1 of 7
Enter your guess (1-100): abc
Invalid input 'abc'. Please enter a whole number. (Attempt not used)
Attempt 1 of 7
Enter your guess (1-100): 50
Too Low!
Smart hint: The number is between 51 and 100 (50 valid numbers remain).
Guesses so far: 50 -> Too Low!

Attempt 2 of 7
Enter your guess (1-100): 75
Too High!
Smart hint: The number is between 51 and 74 (24 valid numbers remain).
Guesses so far: 50 -> Too Low!, 75 -> Too High!

Attempt 3 of 7
Enter your guess (1-100): 62
Correct!
Guesses so far: 50 -> Too Low!, 75 -> Too High!, 62 -> Correct!

You Won in 3 attempt(s)!
Round 1 - guessed in 3 attempts

Play again? (yes/no): no

========================================
Session Summary
---------------
Rounds Played : 1
Wins          : 1
Losses        : 0
Win Rate      : 100.0%
Best Win      : 3 attempt(s)
Avg Win Tries : 3.00 attempt(s)
========================================
Thanks for playing!
```
