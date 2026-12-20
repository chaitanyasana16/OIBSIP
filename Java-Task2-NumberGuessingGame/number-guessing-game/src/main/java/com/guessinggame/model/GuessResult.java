package com.guessinggame.model;

/**
 * Result returned after evaluating a single valid guess against the secret number.
 */
public enum GuessResult {
    TOO_HIGH("Too High!"),
    TOO_LOW("Too Low!"),
    CORRECT("Correct!");

    private final String message;

    GuessResult(String message) {
        this.message = message;
    }

    /**
     * Returns the user-facing hint message for this result.
     */
    public String getMessage() {
        return message;
    }
}
