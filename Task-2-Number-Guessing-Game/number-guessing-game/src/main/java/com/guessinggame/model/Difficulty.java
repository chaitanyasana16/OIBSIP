package com.guessinggame.model;

/**
 * Difficulty levels defining the inclusive guessing range and attempt limit.
 */
public enum Difficulty {
    EASY(1, 50, 10, "Easy"),
    MEDIUM(1, 100, 7, "Medium"),
    HARD(1, 200, 5, "Hard");

    private final int min;
    private final int max;
    private final int maxAttempts;
    private final String label;

    Difficulty(int min, int max, int maxAttempts, String label) {
        this.min = min;
        this.max = max;
        this.maxAttempts = maxAttempts;
        this.label = label;
    }

    /**
     * Returns the inclusive lower bound of the secret number range.
     */
    public int getMin() {
        return min;
    }

    /**
     * Returns the inclusive upper bound of the secret number range.
     */
    public int getMax() {
        return max;
    }

    /**
     * Returns the maximum number of valid guesses allowed per round.
     */
    public int getMaxAttempts() {
        return maxAttempts;
    }

    /**
     * Returns the human-readable difficulty name.
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label + " (" + min + "-" + max + ", " + maxAttempts + " attempts)";
    }
}
