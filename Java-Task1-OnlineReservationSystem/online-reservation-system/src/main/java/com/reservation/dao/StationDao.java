package com.reservation.dao;

import com.reservation.db.DatabaseManager;
import com.reservation.model.Station;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the {@code stations} table.
 */
public class StationDao {

    private static final String FIND_ALL_SQL =
            "SELECT code, name FROM stations ORDER BY name ASC";

    private final DatabaseManager dbManager;

    public StationDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Returns all stations sorted alphabetically by station name.
     */
    public List<Station> findAll() throws SQLException {
        List<Station> stations = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_ALL_SQL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stations.add(new Station(
                        rs.getString("code"),
                        rs.getString("name")
                ));
            }
        }
        return stations;
    }
}
