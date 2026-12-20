package com.reservation.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * JDK-only password hashing utility using PBKDF2WithHmacSHA256 with a random per-user salt.
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PasswordUtil() {
        // Utility class
    }

    /**
     * Generates a cryptographically strong random salt encoded as Base64.
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Hashes a password with the provided Base64-encoded salt and returns a Base64 hash.
     * The password char array is NOT cleared here so callers control its lifecycle.
     */
    public static String hashPassword(char[] password, String base64Salt) {
        byte[] salt = Base64.getDecoder().decode(base64Salt);
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Password hashing failed", ex);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Verifies a candidate password against a stored Base64 hash and salt using
     * constant-time comparison ({@link MessageDigest#isEqual}) to prevent timing attacks.
     */
    public static boolean verifyPassword(char[] candidatePassword, String storedBase64Hash, String storedBase64Salt) {
        String candidateHash = hashPassword(candidatePassword, storedBase64Salt);
        byte[] candidateBytes = Base64.getDecoder().decode(candidateHash);
        byte[] storedBytes = Base64.getDecoder().decode(storedBase64Hash);
        try {
            return MessageDigest.isEqual(candidateBytes, storedBytes);
        } finally {
            Arrays.fill(candidateBytes, (byte) 0);
            Arrays.fill(storedBytes, (byte) 0);
        }
    }
}
