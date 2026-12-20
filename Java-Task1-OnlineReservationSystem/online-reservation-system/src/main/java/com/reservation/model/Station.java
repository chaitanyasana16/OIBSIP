package com.reservation.model;

/**
 * Immutable model representing a railway station.
 */
public record Station(String code, String name) {

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
