package com.reservation.dao;

import com.reservation.db.DatabaseManager;
import com.reservation.model.Train;
import com.reservation.model.TrainAvailability;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for the {@code trains} and {@code train_schedules} tables.
 */
public class TrainDao {

    private static final String FIND_BY_NUMBER_SQL =
            "SELECT train_no, train_name FROM trains WHERE train_no = ?";

    private static final String FIND_AVAILABLE_SQL = """
            SELECT t.train_no, t.train_name,
                   s1.station_code AS src_code, s2.station_code AS dst_code,
                   s1.departure_time, s2.arrival_time,
                   (s2.day_offset - s1.day_offset) AS day_diff
            FROM trains t
            INNER JOIN train_schedules s1 ON t.train_no = s1.train_no
            INNER JOIN train_schedules s2 ON t.train_no = s2.train_no
            WHERE s1.station_code = ?
              AND s2.station_code = ?
              AND s1.stop_order < s2.stop_order
            ORDER BY s1.departure_time ASC
            """;

    private static final String FIND_TIMING_SQL = """
            SELECT t.train_no, t.train_name,
                   s1.station_code AS src_code, s2.station_code AS dst_code,
                   s1.departure_time, s2.arrival_time,
                   (s2.day_offset - s1.day_offset) AS day_diff
            FROM trains t
            INNER JOIN train_schedules s1 ON t.train_no = s1.train_no
            INNER JOIN train_schedules s2 ON t.train_no = s2.train_no
            WHERE t.train_no = ?
              AND s1.station_code = ?
              AND s2.station_code = ?
              AND s1.stop_order < s2.stop_order
            """;

    private final DatabaseManager dbManager;

    public TrainDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Finds a train by its numeric train number.
     */
    public Optional<Train> findByTrainNo(int trainNo) throws SQLException {
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_NUMBER_SQL)) {
            ps.setInt(1, trainNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Train(
                            rs.getInt("train_no"),
                            rs.getString("train_name")
                    ));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Finds all trains that run from {@code sourceCode} to {@code destinationCode}
     * with their departure and arrival times.
     */
    public List<TrainAvailability> findAvailableTrains(String sourceCode, String destinationCode) throws SQLException {
        List<TrainAvailability> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_AVAILABLE_SQL)) {
            ps.setString(1, sourceCode);
            ps.setString(2, destinationCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAvailability(rs));
                }
            }
        }
        return list;
    }

    /**
     * Finds schedule timing for a specific train running from {@code sourceCode} to {@code destinationCode}.
     */
    public Optional<TrainAvailability> findScheduleTiming(int trainNo, String sourceCode, String destinationCode)
            throws SQLException {
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_TIMING_SQL)) {
            ps.setInt(1, trainNo);
            ps.setString(2, sourceCode);
            ps.setString(3, destinationCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapAvailability(rs));
                }
            }
        }
        return Optional.empty();
    }

    private TrainAvailability mapAvailability(ResultSet rs) throws SQLException {
        return new TrainAvailability(
                rs.getInt("train_no"),
                rs.getString("train_name"),
                rs.getString("src_code"),
                rs.getString("dst_code"),
                rs.getString("departure_time"),
                rs.getString("arrival_time"),
                rs.getInt("day_diff")
        );
    }
}
