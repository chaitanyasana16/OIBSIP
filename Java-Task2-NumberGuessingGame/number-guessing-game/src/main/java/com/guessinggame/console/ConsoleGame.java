package com.guessinggame.console;

import com.guessinggame.engine.GameEngine;
import com.guessinggame.engine.ScoreBoard;
import com.guessinggame.model.Difficulty;
import com.guessinggame.model.GuessResult;
import com.guessinggame.model.RoundRecord;
import com.guessinggame.model.RoundState;

import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * Scanner-based console interface powered by {@link GameEngine} and {@link ScoreBoard}.
 */
public class ConsoleGame {

    private static final String SEPARATOR = "========================================";
    private final GameEngine engine;
    private final ScoreBoard scoreBoard;

    /**
     * Creates a console UI bound to the given engine and scoreboard.
     */
    public ConsoleGame(GameEngine engine, ScoreBoard scoreBoard) {
        this.engine = engine;
        this.scoreBoard = scoreBoard;
    }

    /**
     * Starts the interactive console game loop using a single {@link Scanner} on {@code System.in}.
     */
    public void run() {
        try (Scanner scanner = new Scanner(System.in)) {
            printBanner();
            boolean keepPlaying = true;
            Difficulty currentDifficulty = Difficulty.MEDIUM;

            while (keepPlaying) {
                currentDifficulty = promptDifficulty(scanner, currentDifficulty);
                engine.startRound(currentDifficulty);
                playRound(scanner);

                boolean won = engine.getState() == RoundState.WON;
                RoundRecord record = scoreBoard.recordRound(
                        engine.getDifficulty(),
                        engine.getSecret(),
                        engine.getAttemptsUsed(),
                        won
                );
                System.out.println(record.summaryLine());
                System.out.println();

                keepPlaying = promptPlayAgain(scanner);
            }

            System.out.println();
            System.out.println(SEPARATOR);
            System.out.println(scoreBoard.formatSessionSummary());
            System.out.println(SEPARATOR);
            System.out.println("Thanks for playing!");
        }
    }

    private void printBanner() {
        System.out.println(SEPARATOR);
        System.out.println("       NUMBER GUESSING GAME");
        System.out.println(SEPARATOR);
        System.out.println("Guess the secret number within the");
        System.out.println("given attempts. Good luck!");
        System.out.println();
    }

    private Difficulty promptDifficulty(Scanner scanner, Difficulty defaultDifficulty) {
        System.out.println("Select difficulty:");
        System.out.println("  1. " + Difficulty.EASY);
        System.out.println("  2. " + Difficulty.MEDIUM + " [default]");
        System.out.println("  3. " + Difficulty.HARD);

        while (true) {
            System.out.print("Choice (1-3, Enter for " + defaultDifficulty.getLabel() + "): ");
            String line = readLineOrNull(scanner);
            if (line == null || line.isEmpty()) {
                return defaultDifficulty;
            }
            switch (line) {
                case "1" -> {
                    return Difficulty.EASY;
                }
                case "2" -> {
                    return Difficulty.MEDIUM;
                }
                case "3" -> {
                    return Difficulty.HARD;
                }
                default -> System.out.println("Please enter 1, 2, or 3.");
            }
        }
    }

    private void playRound(Scanner scanner) {
        Difficulty diff = engine.getDifficulty();
        System.out.println();
        System.out.println("----------------------------------------");
        System.out.println("New Round (" + diff.getLabel() + "): Guess a number between "
                + diff.getMin() + " and " + diff.getMax() + ".");

        while (engine.getState() == RoundState.IN_PROGRESS) {
            int attemptNumber = engine.getAttemptsUsed() + 1;
            System.out.println("Attempt " + attemptNumber + " of " + engine.getMaxAttempts());
            System.out.print("Enter your guess (" + diff.getMin() + "-" + diff.getMax() + "): ");

            String line = readLineOrNull(scanner);
            if (line == null) {
                System.out.println("Input stream closed. Ending round.");
                return;
            }

            if (line.isEmpty()) {
                System.out.println("Empty input! Please enter a valid number. (Attempt not used)");
                continue;
            }

            final int guessValue;
            try {
                guessValue = Integer.parseInt(line);
            } catch (NumberFormatException ex) {
                System.out.println("Invalid input '" + line + "'. Please enter a whole number. (Attempt not used)");
                continue;
            }

            final GuessResult result;
            try {
                result = engine.guess(guessValue);
            } catch (IllegalArgumentException ex) {
                System.out.println(ex.getMessage() + " (Attempt not used)");
                continue;
            }

            System.out.println(result.getMessage());

            if (engine.getState() == RoundState.IN_PROGRESS) {
                System.out.println("Smart hint: The number is between "
                        + engine.getLow() + " and " + engine.getHigh()
                        + " (" + engine.getRemainingNumbersCount() + " valid numbers remain).");
            }

            String historyText = engine.getHistory().stream()
                    .map(GameEngine.GuessEntry::toString)
                    .collect(Collectors.joining(", "));
            System.out.println("Guesses so far: " + historyText);
            System.out.println();
        }

        if (engine.getState() == RoundState.LOST) {
            System.out.println("You Lost! The number was " + engine.getSecret() + ".");
        } else {
            System.out.println("You Won in " + engine.getAttemptsUsed() + " attempt(s)!");
        }
    }

    private boolean promptPlayAgain(Scanner scanner) {
        while (true) {
            System.out.print("Play again? (yes/no): ");
            String line = readLineOrNull(scanner);
            if (line == null) {
                return false;
            }
            String normalized = line.toLowerCase();
            if ("y".equals(normalized) || "yes".equals(normalized)) {
                System.out.println();
                return true;
            }
            if ("n".equals(normalized) || "no".equals(normalized)) {
                return false;
            }
            System.out.println("Please answer 'yes' or 'no' (or y/n).");
        }
    }

    private String readLineOrNull(Scanner scanner) {
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }
}
