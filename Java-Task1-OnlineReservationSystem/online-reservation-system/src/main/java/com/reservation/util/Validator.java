package com.reservation.util;

import com.reservation.model.Station;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Centralised input validation utility for all forms.
 * Returns structured {@link ValidationResult} objects so UI layers can display
 * all error messages together and focus the first invalid component.
 */
public final class Validator {

    public static final String FIELD_USERNAME = "username";
    public static final String FIELD_PASSWORD = "password";
    public static final String FIELD_PASSENGER_NAME = "passengerName";
    public static final String FIELD_TRAIN_NO = "trainNo";
    public static final String FIELD_CLASS_TYPE = "classType";
    public static final String FIELD_JOURNEY_DATE = "journeyDate";
    public static final String FIELD_SOURCE = "source";
    public static final String FIELD_DESTINATION = "destination";
    public static final String FIELD_PNR = "pnr";

    private static final Pattern PASSENGER_NAME_PATTERN = Pattern.compile("^[A-Za-z ]{2,50}$");
    private static final Pattern TRAIN_NO_PATTERN = Pattern.compile("^\\d{3,5}$");
    private static final Pattern PNR_PATTERN = Pattern.compile("^\\d{10}$");
    private static final int MAX_ADVANCE_DAYS = 120;

    // Using 'uuuu' (proleptic year) is mandatory with ResolverStyle.STRICT in Java Time.
    private static final DateTimeFormatter STRICT_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private Validator() {
        // Utility class
    }

    /**
     * Outcome of validating a form.
     *
     * @param errors            ordered list of human-readable error messages
     * @param firstInvalidField identifier constant for the first field that failed validation
     */
    public record ValidationResult(List<String> errors, String firstInvalidField) {
        public boolean isValid() {
            return errors.isEmpty();
        }

        public String toBulletMessage() {
            StringBuilder sb = new StringBuilder("Please fix the following errors:\n\n");
            for (String error : errors) {
                sb.append("• ").append(error).append('\n');
            }
            return sb.toString().trim();
        }
    }

    /**
     * Validates login fields (non-empty after trimming).
     */
    public static ValidationResult validateLogin(String username, char[] password) {
        List<String> errors = new ArrayList<>();
        String firstField = null;

        String trimmedUser = username == null ? "" : username.trim();
        if (trimmedUser.isEmpty()) {
            errors.add("Username is required.");
            firstField = FIELD_USERNAME;
        }

        if (password == null || password.length == 0 || new String(password).trim().isEmpty()) {
            errors.add("Password is required.");
            if (firstField == null) {
                firstField = FIELD_PASSWORD;
            }
        }

        return new ValidationResult(errors, firstField);
    }

    /**
     * Validates all reservation booking form inputs.
     *
     * @param trainExists true if the entered train number matches a row in the {@code trains} table
     */
    public static ValidationResult validateBooking(
            String passengerName,
            String trainNoText,
            boolean trainExists,
            String classType,
            String journeyDateText,
            Station source,
            Station destination
    ) {
        List<String> errors = new ArrayList<>();
        String firstField = null;

        // 1. Passenger name: required, letters and spaces only, 2-50 chars
        String trimmedName = passengerName == null ? "" : passengerName.trim();
        if (trimmedName.isEmpty()) {
            errors.add("Passenger name is required.");
            firstField = FIELD_PASSENGER_NAME;
        } else if (!PASSENGER_NAME_PATTERN.matcher(trimmedName).matches()) {
            errors.add("Passenger name must contain only letters and spaces (2 to 50 characters).");
            firstField = FIELD_PASSENGER_NAME;
        }

        // 2. Train number: required, numeric 3-5 digits, must exist in database
        String trimmedTrainNo = trainNoText == null ? "" : trainNoText.trim();
        if (trimmedTrainNo.isEmpty()) {
            errors.add("Train number is required.");
            if (firstField == null) {
                firstField = FIELD_TRAIN_NO;
            }
        } else if (!TRAIN_NO_PATTERN.matcher(trimmedTrainNo).matches()) {
            errors.add("Train number must be numeric and 3 to 5 digits long.");
            if (firstField == null) {
                firstField = FIELD_TRAIN_NO;
            }
        } else if (!trainExists) {
            errors.add("Train number " + trimmedTrainNo + " does not exist in our records.");
            if (firstField == null) {
                firstField = FIELD_TRAIN_NO;
            }
        }

        // 3. Class type: required
        if (classType == null || classType.trim().isEmpty()) {
            errors.add("Class type is required.");
            if (firstField == null) {
                firstField = FIELD_CLASS_TYPE;
            }
        }

        // 4. Date of journey: strict yyyy-MM-dd, today..today+120 days
        String trimmedDate = journeyDateText == null ? "" : journeyDateText.trim();
        if (trimmedDate.isEmpty()) {
            errors.add("Date of journey is required (format yyyy-MM-dd).");
            if (firstField == null) {
                firstField = FIELD_JOURNEY_DATE;
            }
        } else {
            try {
                LocalDate journeyDate = LocalDate.parse(trimmedDate, STRICT_DATE_FORMATTER);
                LocalDate today = LocalDate.now();
                LocalDate maxDate = today.plusDays(MAX_ADVANCE_DAYS);
                if (journeyDate.isBefore(today)) {
                    errors.add("Date of journey cannot be in the past.");
                    if (firstField == null) {
                        firstField = FIELD_JOURNEY_DATE;
                    }
                } else if (journeyDate.isAfter(maxDate)) {
                    errors.add("Date of journey must be within " + MAX_ADVANCE_DAYS + " days from today (up to " + maxDate + ").");
                    if (firstField == null) {
                        firstField = FIELD_JOURNEY_DATE;
                    }
                }
            } catch (DateTimeParseException ex) {
                errors.add("Date of journey must be a valid calendar date in yyyy-MM-dd format.");
                if (firstField == null) {
                    firstField = FIELD_JOURNEY_DATE;
                }
            }
        }

        // 5. Source station: required
        if (source == null) {
            errors.add("Source station is required.");
            if (firstField == null) {
                firstField = FIELD_SOURCE;
            }
        }

        // 6. Destination station: required and must differ from source
        if (destination == null) {
            errors.add("Destination station is required.");
            if (firstField == null) {
                firstField = FIELD_DESTINATION;
            }
        } else if (source != null && source.code().equals(destination.code())) {
            errors.add("Source and destination stations must be different.");
            if (firstField == null) {
                firstField = FIELD_DESTINATION;
            }
        }

        return new ValidationResult(errors, firstField);
    }

    /**
     * Validates a PNR input string (exactly 10 digits after trimming).
     */
    public static ValidationResult validatePnr(String pnrText) {
        List<String> errors = new ArrayList<>();
        String firstField = null;

        String trimmedPnr = pnrText == null ? "" : pnrText.trim();
        if (trimmedPnr.isEmpty()) {
            errors.add("PNR number is required.");
            firstField = FIELD_PNR;
        } else if (!PNR_PATTERN.matcher(trimmedPnr).matches()) {
            errors.add("PNR must be exactly 10 digits.");
            firstField = FIELD_PNR;
        }

        return new ValidationResult(errors, firstField);
    }
}
