package com.reservation.dao;

import com.reservation.db.DatabaseManager;
import com.reservation.model.Reservation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Data Access Object for the {@code reservations} table.
 */
public class ReservationDao {

    private static final String INSERT_SQL = """
            INSERT INTO reservations (
                pnr, passenger_name, train_no, class_type,
                journey_date, source, destination,
                departure_time, arrival_time, booked_at, booked_by
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_PNR_SQL = """
            SELECT r.pnr, r.passenger_name, r.train_no, t.train_name,
                   r.class_type, r.journey_date, r.source, r.destination,
                   r.departure_time, r.arrival_time, r.booked_at, r.booked_by
            FROM reservations r
            INNER JOIN trains t ON r.train_no = t.train_no
            WHERE r.pnr = ?
            """;

    private static final String DELETE_BY_PNR_SQL =
            "DELETE FROM reservations WHERE pnr = ?";

    private final DatabaseManager dbManager;

    public ReservationDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Inserts a reservation row. Throws {@link SQLException} on constraint violations
     * (such as a duplicate PNR or invalid train foreign key).
     */
    public void insert(Reservation reservation) throws SQLException {
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
            ps.setString(1, reservation.pnr());
            ps.setString(2, reservation.passengerName());
            ps.setInt(3, reservation.trainNo());
            ps.setString(4, reservation.classType());
            ps.setString(5, reservation.journeyDate());
            ps.setString(6, reservation.source());
            ps.setString(7, reservation.destination());
            ps.setString(8, reservation.departureTime());
            ps.setString(9, reservation.arrivalTime());
            ps.setString(10, reservation.bookedAt());
            ps.setString(11, reservation.bookedBy());
            ps.executeUpdate();
        }
    }

    /**
     * Fetches a reservation and its associated train name by PNR.
     */
    public Optional<Reservation> findByPnr(String pnr) throws SQLException {
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_PNR_SQL)) {
            ps.setString(1, pnr);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Reservation(
                            rs.getString("pnr"),
                            rs.getString("passenger_name"),
                            rs.getInt("train_no"),
                            rs.getString("train_name"),
                            rs.getString("class_type"),
                            rs.getString("journey_date"),
                            rs.getString("source"),
                            rs.getString("destination"),
                            rs.getString("departure_time"),
                            rs.getString("arrival_time"),
                            rs.getString("booked_at"),
                            rs.getString("booked_by")
                    ));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Deletes a reservation by PNR and returns {@code true} if a row was deleted.
     */
    public boolean deleteByPnr(String pnr) throws SQLException {
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE_BY_PNR_SQL)) {
            ps.setString(1, pnr);
            return ps.executeUpdate() > 0;
        }
    }
}
