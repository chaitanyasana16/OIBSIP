package com.reservation.util;

import java.security.SecureRandom;

/**
 * Generates cryptographically random 10-digit numeric PNR strings.
 * Final uniqueness is enforced by the PRIMARY KEY constraint on {@code reservations.pnr}.
 */
public final class PnrGenerator {

    private static final int PNR_LENGTH = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PnrGenerator() {
        // Utility class
    }

    /**
     * Generates a random 10-digit numeric PNR (leading digit is 1-9 so it never looks empty/truncated).
     */
    public static String generate() {
        StringBuilder sb = new StringBuilder(PNR_LENGTH);
        sb.append(1 + SECURE_RANDOM.nextInt(9));
        for (int i = 1; i < PNR_LENGTH; i++) {
            sb.append(SECURE_RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}
