package com.guessinggame.engine;

import com.guessinggame.model.Difficulty;
import com.guessinggame.model.GuessResult;
import com.guessinggame.model.RoundState;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link GameEngine} using a deterministic fixed-value {@link Random}.
 */
class GameEngineTest {

    /**
     * Test double returning a predetermined offset from {@link Random#nextInt(int)}.
     */
    private static final class FixedRandom extends Random {
        private static final long serialVersionUID = 1L;
        private final int nextValue;

        private FixedRandom(int nextValue) {
            this.nextValue = nextValue;
        }

        @Override
        public int nextInt(int bound) {
            return Math.floorMod(nextValue, bound);
        }
    }

    @Test
    void correctGuessWinsAndRevealsSecret() {
        // With nextInt returning 41 and MEDIUM min=1, secret = 42.
        GameEngine engine = new GameEngine(new FixedRandom(41));
        engine.startRound(Difficulty.MEDIUM);

        assertEquals(GuessResult.CORRECT, engine.guess(42));
        assertEquals(RoundState.WON, engine.getState());
        assertEquals(1, engine.getAttemptsUsed());
        assertEquals(42, engine.getSecret());
        assertEquals(1, engine.getHistory().size());
    }

    @Test
    void tooHighAndTooLowUpdateNarrowedBounds() {
        // Secret = 50 on MEDIUM (1-100).
        GameEngine engine = new GameEngine(new FixedRandom(49));
        engine.startRound(Difficulty.MEDIUM);

        assertEquals(GuessResult.TOO_LOW, engine.guess(25));
        assertEquals(26, engine.getLow());
        assertEquals(100, engine.getHigh());
        assertEquals(75, engine.getRemainingNumbersCount());

        assertEquals(GuessResult.TOO_HIGH, engine.guess(75));
        assertEquals(26, engine.getLow());
        assertEquals(74, engine.getHigh());
        assertEquals(49, engine.getRemainingNumbersCount());
    }

    @Test
    void lossAfterMaxAttemptsRevealsSecret() {
        // Secret = 10 on HARD (1-200, 5 attempts).
        GameEngine engine = new GameEngine(new FixedRandom(9));
        engine.startRound(Difficulty.HARD);

        for (int i = 0; i < 4; i++) {
            assertEquals(GuessResult.TOO_HIGH, engine.guess(100 + i));
            assertEquals(RoundState.IN_PROGRESS, engine.getState());
        }
        assertEquals(GuessResult.TOO_HIGH, engine.guess(150));
        assertEquals(RoundState.LOST, engine.getState());
        assertEquals(5, engine.getAttemptsUsed());
        assertEquals(10, engine.getSecret());
    }

    @Test
    void outOfRangeGuessRejectedWithoutConsumingAttempt() {
        GameEngine engine = new GameEngine(new FixedRandom(10));
        engine.startRound(Difficulty.EASY);

        assertThrows(IllegalArgumentException.class, () -> engine.guess(0));
        assertThrows(IllegalArgumentException.class, () -> engine.guess(51));
        assertThrows(IllegalArgumentException.class, () -> engine.guess(-5));
        assertEquals(0, engine.getAttemptsUsed());
        assertTrue(engine.getHistory().isEmpty());
    }

    @Test
    void guessAfterRoundEndIsRejected() {
        GameEngine engine = new GameEngine(new FixedRandom(4));
        engine.startRound(Difficulty.EASY);
        engine.guess(5);

        assertEquals(RoundState.WON, engine.getState());
        assertThrows(IllegalStateException.class, () -> engine.guess(5));
    }

    @Test
    void getSecretThrowsWhileRoundInProgress() {
        GameEngine engine = new GameEngine(new FixedRandom(20));
        engine.startRound(Difficulty.MEDIUM);

        assertThrows(IllegalStateException.class, engine::getSecret);
    }

    @Test
    void eachDifficultyHasExpectedBoundsAndAttemptLimit() {
        assertEquals(1, Difficulty.EASY.getMin());
        assertEquals(50, Difficulty.EASY.getMax());
        assertEquals(10, Difficulty.EASY.getMaxAttempts());

        assertEquals(1, Difficulty.MEDIUM.getMin());
        assertEquals(100, Difficulty.MEDIUM.getMax());
        assertEquals(7, Difficulty.MEDIUM.getMaxAttempts());

        assertEquals(1, Difficulty.HARD.getMin());
        assertEquals(200, Difficulty.HARD.getMax());
        assertEquals(5, Difficulty.HARD.getMaxAttempts());
    }
}
