package com.reservation.model;

/**
 * Immutable model representing an authenticated application user.
 */
public record User(int id, String username, String passwordHash, String salt) {
}
