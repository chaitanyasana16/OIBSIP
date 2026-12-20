package com.reservation.model;

/**
 * Represents a train available between a selected source and destination station,
 * including scheduled departure/arrival times and day difference.
 */
public record TrainAvailability(
        int trainNo,
        String trainName,
        String sourceCode,
        String destinationCode,
        String departureTime,
        String arrivalTime,
        int dayDiff
) {
    /**
     * Formats the timing summary for display in text fields and dialogs.
     */
    public String formattedTiming() {
        if (dayDiff > 0) {
            return departureTime + " -> " + arrivalTime + " (+" + dayDiff + "d)";
        }
        return departureTime + " -> " + arrivalTime + " (Same day)";
    }
}
