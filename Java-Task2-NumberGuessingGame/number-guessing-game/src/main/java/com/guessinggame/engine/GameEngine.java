package com.guessinggame.engine;

import com.guessinggame.model.Difficulty;
import com.guessinggame.model.GuessResult;
import com.guessinggame.model.RoundState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Pure, UI-independent game engine for the Number Guessing Game.
 * Contains no console I/O, no Swing code, and no {@code System.exit} calls.
 */
public class GameEngine {

    /**
     * Immutable entry representing one valid guess and the resulting hint.
     */
    public record GuessEntry(int guess, GuessResult result) {
        @Override
        public String toString() {
            return guess + " -> " + result.getMessage();
        }
    }

    private final Random random;
    private final List<GuessEntry> history = new ArrayList<>();

    private Difficulty difficulty = Difficulty.MEDIUM;
    private int secret;
    private int attemptsUsed;
    private int low;
    private int high;
    private RoundState state = RoundState.IN_PROGRESS;
    private boolean roundStarted;

    /**
     * Creates a new engine using the provided {@link Random} source for testability.
     *
     * @param random non-null random generator
     */
    public GameEngine(Random random) {
        this.random = Objects.requireNonNull(random, "random must not be null");
        startRound(Difficulty.MEDIUM);
    }

    /**
     * Starts a fresh round at the given difficulty level and generates a new secret number.
     *
     * @param selectedDifficulty non-null difficulty configuration
     */
    public void startRound(Difficulty selectedDifficulty) {
        this.difficulty = Objects.requireNonNull(selectedDifficulty, "difficulty must not be null");
        int bound = difficulty.getMax() - difficulty.getMin() + 1;
        this.secret = random.nextInt(bound) + difficulty.getMin();
        this.attemptsUsed = 0;
        this.low = difficulty.getMin();
        this.high = difficulty.getMax();
        this.history.clear();
        this.state = RoundState.IN_PROGRESS;
        this.roundStarted = true;
    }

    /**
     * Evaluates a player's guess against the current secret number.
     *
     * @param value integer guess within the current difficulty's inclusive range
     * @return {@link GuessResult#TOO_HIGH}, {@link GuessResult#TOO_LOW}, or {@link GuessResult#CORRECT}
     * @throws IllegalStateException    if the round is already WON or LOST
     * @throws IllegalArgumentException if {@code value} is outside {@code [min, max]}
     */
    public GuessResult guess(int value) {
        if (!roundStarted || state != RoundState.IN_PROGRESS) {
            throw new IllegalStateException("Cannot submit a guess when no round is in progress.");
        }
        if (value < difficulty.getMin() || value > difficulty.getMax()) {
            throw new IllegalArgumentException(
                    "Guess must be between " + difficulty.getMin() + " and " + difficulty.getMax() + "."
            );
        }

        attemptsUsed++;
        GuessResult result;

        if (value == secret) {
            result = GuessResult.CORRECT;
            state = RoundState.WON;
            low = secret;
            high = secret;
        } else if (value > secret) {
            result = GuessResult.TOO_HIGH;
            if (value - 1 < high) {
                high = value - 1;
            }
            if (attemptsUsed >= difficulty.getMaxAttempts()) {
                state = RoundState.LOST;
            }
        } else {
            result = GuessResult.TOO_LOW;
            if (value + 1 > low) {
                low = value + 1;
            }
            if (attemptsUsed >= difficulty.getMaxAttempts()) {
                state = RoundState.LOST;
            }
        }

        history.add(new GuessEntry(value, result));
        return result;
    }

    /**
     * Returns the secret number ONLY after the current round has finished.
     *
     * @throws IllegalStateException if the round is still {@link RoundState#IN_PROGRESS}
     */
    public int getSecret() {
        if (state == RoundState.IN_PROGRESS) {
            throw new IllegalStateException("Secret number is hidden while the round is in progress.");
        }
        return secret;
    }

    /**
     * Returns the active difficulty level.
     */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /**
     * Returns the number of valid guesses consumed in the current round.
     */
    public int getAttemptsUsed() {
        return attemptsUsed;
    }

    /**
     * Returns the maximum number of valid guesses allowed in the current round.
     */
    public int getMaxAttempts() {
        return difficulty.getMaxAttempts();
    }

    /**
     * Returns the number of remaining valid attempts.
     */
    public int getAttemptsRemaining() {
        return difficulty.getMaxAttempts() - attemptsUsed;
    }

    /**
     * Returns the narrowed inclusive lower bound based on previous TOO_LOW hints.
     */
    public int getLow() {
        return low;
    }

    /**
     * Returns the narrowed inclusive upper bound based on previous TOO_HIGH hints.
     */
    public int getHigh() {
        return high;
    }

    /**
     * Returns how many valid numbers remain in the narrowed range.
     */
    public int getRemainingNumbersCount() {
        return Math.max(0, high - low + 1);
    }

    /**
     * Returns an unmodifiable list of all valid guesses made in the current round.
     */
    public List<GuessEntry> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Returns the current lifecycle state of the round.
     */
    public RoundState getState() {
        return state;
    }
}
