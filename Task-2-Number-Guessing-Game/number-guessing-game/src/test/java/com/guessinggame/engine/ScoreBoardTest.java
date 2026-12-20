package com.guessinggame.engine;

import com.guessinggame.model.Difficulty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link ScoreBoard} covering stats and empty-board safety.
 */
class ScoreBoardTest {

    @Test
    void emptyBoardReturnsSafeDefaultsWithoutDivisionByZero() {
        ScoreBoard board = new ScoreBoard();

        assertEquals(0, board.getRoundsPlayed());
        assertEquals(0, board.getWins());
        assertEquals(0, board.getLosses());
        assertEquals(0.0, board.getWinRatePercent(), 0.0001);
        assertTrue(board.getBestAttempts().isEmpty());
        assertTrue(board.getAverageWinAttempts().isEmpty());
        assertTrue(board.formatSessionSummary().contains("N/A"));
    }

    @Test
    void computesWinRateBestScoreAndAverageAcrossWins() {
        ScoreBoard board = new ScoreBoard();
        board.recordRound(Difficulty.MEDIUM, 42, 4, true);
        board.recordRound(Difficulty.HARD, 150, 5, false);
        board.recordRound(Difficulty.EASY, 12, 2, true);
        board.recordRound(Difficulty.MEDIUM, 77, 6, true);

        assertEquals(4, board.getRoundsPlayed());
        assertEquals(3, board.getWins());
        assertEquals(1, board.getLosses());
        assertEquals(75.0, board.getWinRatePercent(), 0.0001);
        assertEquals(2, board.getBestAttempts().getAsInt());
        assertEquals(4.0, board.getAverageWinAttempts().getAsDouble(), 0.0001);
    }

    @Test
    void summaryLineFormattingMatchesWonAndLostFormats() {
        ScoreBoard board = new ScoreBoard();
        var win = board.recordRound(Difficulty.EASY, 10, 3, true);
        var loss = board.recordRound(Difficulty.HARD, 199, 5, false);

        assertEquals("Round 1 - guessed in 3 attempts", win.summaryLine());
        assertEquals("Round 2 - not guessed (number was 199)", loss.summaryLine());
    }
}
