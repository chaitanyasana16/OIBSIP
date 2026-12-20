package com.reservation.model;

/**
 * Immutable model representing a ticket reservation record.
 * {@code trainName} is populated via a JOIN with the {@code trains} table when fetching.
 */
public record Reservation(
        String pnr,
        String passengerName,
        int trainNo,
        String trainName,
        String classType,
        String journeyDate,
        String source,
        String destination,
        String departureTime,
        String arrivalTime,
        String bookedAt,
        String bookedBy
) {
}
