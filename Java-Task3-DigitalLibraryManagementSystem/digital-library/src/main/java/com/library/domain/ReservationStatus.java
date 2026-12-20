package com.library.domain;

/**
 * Queue lifecycle status for an advance book reservation.
 */
public enum ReservationStatus {
    WAITING,
    READY,
    FULFILLED,
    CANCELLED,
    EXPIRED
}
