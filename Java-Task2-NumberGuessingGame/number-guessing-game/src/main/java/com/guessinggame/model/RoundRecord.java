package com.guessinggame.model;

/**
 * Immutable summary of a completed round stored in the session scoreboard.
 *
 * @param roundNumber  sequential round index starting at 1
 * @param difficulty   difficulty played in this round
 * @param secret       the secret number generated for this round
 * @param attemptsUsed number of valid guesses consumed
 * @param won          {@code true} if the player guessed the secret number
 */
public record RoundRecord(
        int roundNumber,
        Difficulty difficulty,
        int secret,
        int attemptsUsed,
        boolean won
) {
    /**
     * Formats the concise round summary line required by both console and GUI views.
     */
    public String summaryLine() {
        if (won) {
            return "Round " + roundNumber + " - guessed in " + attemptsUsed + " attempts";
        }
        return "Round " + roundNumber + " - not guessed (number was " + secret + ")";
    }
}
