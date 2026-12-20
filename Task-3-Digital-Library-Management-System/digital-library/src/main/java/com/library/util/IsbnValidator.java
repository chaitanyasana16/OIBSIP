package com.library.util;

/**
 * Validates ISBN-10 and ISBN-13 strings including check-digit verification.
 */
public final class IsbnValidator {

    private IsbnValidator() {
    }

    /**
     * Strips spaces and hyphens so ISBNs can be stored and compared canonically.
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("[\\s-]+", "").toUpperCase();
    }

    /**
     * Returns {@code true} if {@code raw} is a valid ISBN-10 or ISBN-13.
     */
    public static boolean isValid(String raw) {
        String isbn = normalize(raw);
        if (isbn.length() == 10) {
            return isValidIsbn10(isbn);
        }
        if (isbn.length() == 13) {
            return isValidIsbn13(isbn);
        }
        return false;
    }

    private static boolean isValidIsbn10(String isbn) {
        int sum = 0;
        for (int i = 0; i < 9; i++) {
            char c = isbn.charAt(i);
            if (!Character.isDigit(c)) {
                return false;
            }
            sum += (c - '0') * (10 - i);
        }
        char last = isbn.charAt(9);
        if (last == 'X') {
            sum += 10;
        } else if (Character.isDigit(last)) {
            sum += (last - '0');
        } else {
            return false;
        }
        return sum % 11 == 0;
    }

    private static boolean isValidIsbn13(String isbn) {
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            char c = isbn.charAt(i);
            if (!Character.isDigit(c)) {
                return false;
            }
            int digit = c - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        char last = isbn.charAt(12);
        if (!Character.isDigit(last)) {
            return false;
        }
        int expectedCheck = (10 - (sum % 10)) % 10;
        return (last - '0') == expectedCheck;
    }
}
