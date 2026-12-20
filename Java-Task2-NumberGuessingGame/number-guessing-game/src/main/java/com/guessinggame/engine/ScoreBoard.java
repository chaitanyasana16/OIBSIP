package com.guessinggame.engine;

import com.guessinggame.model.Difficulty;
import com.guessinggame.model.RoundRecord;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Tracks completed rounds across a session and computes summary statistics.
 */
public class ScoreBoard {

    private static final double PERCENT_SCALE = 100.0;
    private final List<RoundRecord> records = new ArrayList<>();

    /**
     * Records a completed round and returns the created {@link RoundRecord}.
     */
    public RoundRecord recordRound(Difficulty difficulty, int secret, int attemptsUsed, boolean won) {
        int nextRoundNumber = records.size() + 1;
        RoundRecord record = new RoundRecord(nextRoundNumber, difficulty, secret, attemptsUsed, won);
        records.add(record);
        return record;
    }

    /**
     * Returns an unmodifiable view of all recorded rounds in chronological order.
     */
    public List<RoundRecord> getRecords() {
        return Collections.unmodifiableList(records);
    }

    /**
     * Returns total rounds played.
     */
    public int getRoundsPlayed() {
        return records.size();
    }

    /**
     * Returns total rounds won.
     */
    public int getWins() {
        int wins = 0;
        for (RoundRecord record : records) {
            if (record.won()) {
                wins++;
            }
        }
        return wins;
    }

    /**
     * Returns total rounds lost.
     */
    public int getLosses() {
        return getRoundsPlayed() - getWins();
    }

    /**
     * Returns win rate percentage in {@code [0.0, 100.0]}, or {@code 0.0} when no rounds were played.
     */
    public double getWinRatePercent() {
        int played = getRoundsPlayed();
        if (played == 0) {
            return 0.0;
        }
        return (getWins() * PERCENT_SCALE) / played;
    }

    /**
     * Returns the fewest attempts used in any winning round, if at least one win exists.
     */
    public OptionalInt getBestAttempts() {
        return records.stream()
                .filter(RoundRecord::won)
                .mapToInt(RoundRecord::attemptsUsed)
                .min();
    }

    /**
     * Returns the average attempts across winning rounds, if at least one win exists.
     */
    public OptionalDouble getAverageWinAttempts() {
        return records.stream()
                .filter(RoundRecord::won)
                .mapToInt(RoundRecord::attemptsUsed)
                .average();
    }

    /**
     * Formats a multi-line session summary safe for empty scoreboards.
     */
    public String formatSessionSummary() {
        String bestText = getBestAttempts().isPresent()
                ? getBestAttempts().getAsInt() + " attempt(s)"
                : "N/A";
        String avgText = getAverageWinAttempts().isPresent()
                ? String.format("%.2f attempt(s)", getAverageWinAttempts().getAsDouble())
                : "N/A";

        return String.format(
                """
                Session Summary
                ---------------
                Rounds Played : %d
                Wins          : %d
                Losses        : %d
                Win Rate      : %.1f%%
                Best Win      : %s
                Avg Win Tries : %s""",
                getRoundsPlayed(),
                getWins(),
                getLosses(),
                getWinRatePercent(),
                bestText,
                avgText
        );
    }
}
