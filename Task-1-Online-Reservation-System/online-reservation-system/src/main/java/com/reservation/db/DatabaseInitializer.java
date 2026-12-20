package com.reservation.db;

import com.reservation.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Creates database tables if they do not exist, migrates existing databases safely,
 * and seeds demo user, 25 major stations, 27 trains, and route schedules with timings.
 */
public final class DatabaseInitializer {

    private static final Logger LOGGER = Logger.getLogger(DatabaseInitializer.class.getName());

    private static final String CREATE_USERS_TABLE = """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                password_hash TEXT NOT NULL,
                salt TEXT NOT NULL
            )
            """;

    private static final String CREATE_TRAINS_TABLE = """
            CREATE TABLE IF NOT EXISTS trains (
                train_no INTEGER PRIMARY KEY,
                train_name TEXT NOT NULL
            )
            """;

    private static final String CREATE_STATIONS_TABLE = """
            CREATE TABLE IF NOT EXISTS stations (
                code TEXT PRIMARY KEY,
                name TEXT NOT NULL
            )
            """;

    private static final String CREATE_TRAIN_SCHEDULES_TABLE = """
            CREATE TABLE IF NOT EXISTS train_schedules (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                train_no INTEGER NOT NULL REFERENCES trains(train_no),
                station_code TEXT NOT NULL REFERENCES stations(code),
                stop_order INTEGER NOT NULL,
                arrival_time TEXT NOT NULL,
                departure_time TEXT NOT NULL,
                day_offset INTEGER NOT NULL DEFAULT 0,
                UNIQUE(train_no, station_code),
                UNIQUE(train_no, stop_order)
            )
            """;

    private static final String CREATE_RESERVATIONS_TABLE = """
            CREATE TABLE IF NOT EXISTS reservations (
                pnr TEXT PRIMARY KEY,
                passenger_name TEXT NOT NULL,
                train_no INTEGER NOT NULL REFERENCES trains(train_no),
                class_type TEXT NOT NULL,
                journey_date TEXT NOT NULL,
                source TEXT NOT NULL,
                destination TEXT NOT NULL,
                departure_time TEXT NOT NULL DEFAULT '',
                arrival_time TEXT NOT NULL DEFAULT '',
                booked_at TEXT NOT NULL,
                booked_by TEXT NOT NULL
            )
            """;

    private final DatabaseManager dbManager;

    public DatabaseInitializer(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Ensures schema tables exist, migrates older reservations tables if needed,
     * and seeds demo user, stations, trains, and route schedules idempotently.
     */
    public void initialize() throws SQLException {
        try (Connection conn = dbManager.getConnection()) {
            createSchema(conn);
            migrateReservationsTable(conn);
            seedDemoUser(conn);
            seedStations(conn);
            seedTrains(conn);
            seedSchedules(conn);
        }
        LOGGER.log(Level.INFO, "Database schema, migrations, and seed data verified.");
    }

    private void createSchema(Connection conn) throws SQLException {
        List<String> ddlStatements = List.of(
                CREATE_USERS_TABLE,
                CREATE_TRAINS_TABLE,
                CREATE_STATIONS_TABLE,
                CREATE_TRAIN_SCHEDULES_TABLE,
                CREATE_RESERVATIONS_TABLE
        );
        for (String ddl : ddlStatements) {
            try (PreparedStatement ps = conn.prepareStatement(ddl)) {
                ps.execute();
            }
        }
    }

    private void migrateReservationsTable(Connection conn) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement("PRAGMA table_info(reservations)");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                columns.add(rs.getString("name").toLowerCase());
            }
        }

        if (!columns.contains("departure_time")) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "ALTER TABLE reservations ADD COLUMN departure_time TEXT NOT NULL DEFAULT ''")) {
                ps.execute();
            }
        }
        if (!columns.contains("arrival_time")) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "ALTER TABLE reservations ADD COLUMN arrival_time TEXT NOT NULL DEFAULT ''")) {
                ps.execute();
            }
        }
    }

    private void seedDemoUser(Connection conn) throws SQLException {
        final String checkSql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setString(1, "admin");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return;
                }
            }
        }

        String salt = PasswordUtil.generateSalt();
        char[] defaultPassword = "Admin@123".toCharArray();
        String hash = PasswordUtil.hashPassword(defaultPassword, salt);
        java.util.Arrays.fill(defaultPassword, '\0');

        final String insertSql = "INSERT INTO users (username, password_hash, salt) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setString(1, "admin");
            ps.setString(2, hash);
            ps.setString(3, salt);
            ps.executeUpdate();
        }
    }

    private void seedStations(Connection conn) throws SQLException {
        String[][] stations = {
                {"ADI", "Ahmedabad Junction"},
                {"ASR", "Amritsar Junction"},
                {"BBS", "Bhubaneswar"},
                {"BPL", "Bhopal Junction"},
                {"BRC", "Vadodara Junction"},
                {"BSB", "Varanasi Junction"},
                {"CNB", "Kanpur Central"},
                {"CSMT", "Mumbai CSMT"},
                {"GHY", "Guwahati"},
                {"HWH", "Howrah Junction"},
                {"HYB", "Hyderabad Deccan"},
                {"JP", "Jaipur Junction"},
                {"KGP", "Kharagpur Junction"},
                {"KOAA", "Kolkata"},
                {"LKO", "Lucknow Charbagh"},
                {"MAS", "MGR Chennai Central"},
                {"MMCT", "Mumbai Central"},
                {"NDLS", "New Delhi"},
                {"NGP", "Nagpur Junction"},
                {"PNBE", "Patna Junction"},
                {"PUNE", "Pune Junction"},
                {"SBC", "KSR Bengaluru"},
                {"SC", "Secunderabad Junction"},
                {"SDAH", "Sealdah"},
                {"VSKP", "Visakhapatnam Junction"}
        };

        final String insertSql = "INSERT OR IGNORE INTO stations (code, name) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            for (String[] station : stations) {
                ps.setString(1, station[0]);
                ps.setString(2, station[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void seedTrains(Connection conn) throws SQLException {
        Object[][] trains = {
                {12951, "Mumbai Rajdhani"},
                {12952, "New Delhi Rajdhani"},
                {12301, "Howrah Rajdhani"},
                {12302, "Kolkata Rajdhani"},
                {12002, "Bhopal Shatabdi"},
                {12001, "New Delhi Shatabdi"},
                {12622, "Tamil Nadu Express"},
                {12621, "Tamil Nadu SF Express"},
                {12424, "Dibrugarh Rajdhani"},
                {12423, "New Delhi Dibrugarh Rajdhani"},
                {12259, "Sealdah Duronto"},
                {12904, "Golden Temple Mail"},
                {12839, "Howrah Chennai Mail"},
                {12840, "Chennai Howrah Mail"},
                {22436, "Vande Bharat Express"},
                {22435, "Vande Bharat Return"},
                {12627, "Karnataka Express"},
                {12628, "Karnataka SF Express"},
                {12955, "Mumbai Jaipur SF Express"},
                {12956, "Jaipur Mumbai SF Express"},
                {12124, "Deccan Queen"},
                {12123, "Deccan Queen Return"},
                {12009, "Mumbai Ahmedabad Shatabdi"},
                {12010, "Ahmedabad Mumbai Shatabdi"},
                {12213, "Yesvantpur Duronto"},
                {12049, "Lucknow Shatabdi"},
                {12050, "Lucknow Return Shatabdi"}
        };

        final String insertSql = "INSERT OR IGNORE INTO trains (train_no, train_name) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            for (Object[] train : trains) {
                ps.setInt(1, (Integer) train[0]);
                ps.setString(2, (String) train[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void seedSchedules(Connection conn) throws SQLException {
        // Format: {trainNo, stationCode, stopOrder, arrivalTime, departureTime, dayOffset}
        Object[][] stops = {
                // 12951 Mumbai Rajdhani (MMCT -> NDLS)
                {12951, "MMCT", 1, "Source", "17:00", 0},
                {12951, "BRC", 2, "21:40", "21:50", 0},
                {12951, "BPL", 3, "03:05", "03:15", 1},
                {12951, "NDLS", 4, "08:32", "Dest", 1},

                // 12952 New Delhi Rajdhani (NDLS -> MMCT)
                {12952, "NDLS", 1, "Source", "16:55", 0},
                {12952, "BPL", 2, "22:20", "22:30", 0},
                {12952, "BRC", 3, "03:45", "03:55", 1},
                {12952, "MMCT", 4, "08:35", "Dest", 1},

                // 12301 Howrah Rajdhani (HWH -> NDLS)
                {12301, "HWH", 1, "Source", "16:50", 0},
                {12301, "PNBE", 2, "23:10", "23:20", 0},
                {12301, "BSB", 3, "02:05", "02:15", 1},
                {12301, "CNB", 4, "05:10", "05:15", 1},
                {12301, "NDLS", 5, "10:05", "Dest", 1},

                // 12302 Kolkata Rajdhani (NDLS -> HWH)
                {12302, "NDLS", 1, "Source", "16:50", 0},
                {12302, "CNB", 2, "21:30", "21:35", 0},
                {12302, "BSB", 3, "00:35", "00:45", 1},
                {12302, "PNBE", 4, "03:40", "03:50", 1},
                {12302, "HWH", 5, "09:55", "Dest", 1},

                // 12002 Bhopal Shatabdi (NDLS -> BPL)
                {12002, "NDLS", 1, "Source", "06:00", 0},
                {12002, "CNB", 2, "10:25", "10:30", 0},
                {12002, "BPL", 3, "14:40", "Dest", 0},

                // 12001 New Delhi Shatabdi (BPL -> NDLS)
                {12001, "BPL", 1, "Source", "15:10", 0},
                {12001, "CNB", 2, "19:20", "19:25", 0},
                {12001, "NDLS", 3, "23:50", "Dest", 0},

                // 12622 Tamil Nadu Express (NDLS -> MAS)
                {12622, "NDLS", 1, "Source", "21:05", 0},
                {12622, "BPL", 2, "06:45", "06:55", 1},
                {12622, "NGP", 3, "12:55", "13:05", 1},
                {12622, "SC", 4, "21:10", "21:20", 1},
                {12622, "MAS", 5, "07:05", "Dest", 2},

                // 12621 Tamil Nadu SF Express (MAS -> NDLS)
                {12621, "MAS", 1, "Source", "22:00", 0},
                {12621, "SC", 2, "07:50", "08:00", 1},
                {12621, "NGP", 3, "16:15", "16:25", 1},
                {12621, "BPL", 4, "22:10", "22:20", 1},
                {12621, "NDLS", 5, "06:30", "Dest", 2},

                // 12424 Dibrugarh Rajdhani (NDLS -> GHY)
                {12424, "NDLS", 1, "Source", "16:20", 0},
                {12424, "CNB", 2, "21:05", "21:10", 0},
                {12424, "PNBE", 3, "04:05", "04:15", 1},
                {12424, "GHY", 4, "19:30", "Dest", 1},

                // 12423 New Delhi Dibrugarh Rajdhani (GHY -> NDLS)
                {12423, "GHY", 1, "Source", "06:55", 0},
                {12423, "PNBE", 2, "21:45", "21:55", 0},
                {12423, "CNB", 3, "04:50", "04:55", 1},
                {12423, "NDLS", 4, "10:30", "Dest", 1},

                // 12259 Sealdah Duronto (SDAH -> NDLS)
                {12259, "SDAH", 1, "Source", "18:30", 0},
                {12259, "PNBE", 2, "00:35", "00:45", 1},
                {12259, "CNB", 3, "06:10", "06:15", 1},
                {12259, "NDLS", 4, "11:00", "Dest", 1},

                // 12904 Golden Temple Mail (ASR -> MMCT)
                {12904, "ASR", 1, "Source", "18:55", 0},
                {12904, "NDLS", 2, "03:45", "04:00", 1},
                {12904, "BRC", 3, "18:05", "18:15", 1},
                {12904, "MMCT", 4, "23:35", "Dest", 1},

                // 12839 Howrah Chennai Mail (HWH -> MAS)
                {12839, "HWH", 1, "Source", "23:45", 0},
                {12839, "KGP", 2, "01:30", "01:35", 1},
                {12839, "BBS", 3, "06:10", "06:20", 1},
                {12839, "VSKP", 4, "13:15", "13:35", 1},
                {12839, "MAS", 5, "03:10", "Dest", 2},

                // 12840 Chennai Howrah Mail (MAS -> HWH)
                {12840, "MAS", 1, "Source", "19:15", 0},
                {12840, "VSKP", 2, "08:50", "09:10", 1},
                {12840, "BBS", 3, "15:55", "16:05", 1},
                {12840, "KGP", 4, "20:55", "21:00", 1},
                {12840, "HWH", 5, "23:05", "Dest", 1},

                // 22436 Vande Bharat Express (NDLS -> BSB)
                {22436, "NDLS", 1, "Source", "06:00", 0},
                {22436, "CNB", 2, "10:08", "10:10", 0},
                {22436, "BSB", 3, "14:00", "Dest", 0},

                // 22435 Vande Bharat Return (BSB -> NDLS)
                {22435, "BSB", 1, "Source", "15:00", 0},
                {22435, "CNB", 2, "18:50", "18:52", 0},
                {22435, "NDLS", 3, "23:00", "Dest", 0},

                // 12627 Karnataka Express (SBC -> NDLS)
                {12627, "SBC", 1, "Source", "19:20", 0},
                {12627, "HYB", 2, "07:10", "07:20", 1},
                {12627, "NGP", 3, "17:40", "17:50", 1},
                {12627, "BPL", 4, "23:30", "23:40", 1},
                {12627, "NDLS", 5, "09:00", "Dest", 2},

                // 12628 Karnataka SF Express (NDLS -> SBC)
                {12628, "NDLS", 1, "Source", "20:20", 0},
                {12628, "BPL", 2, "06:05", "06:15", 1},
                {12628, "NGP", 3, "12:15", "12:25", 1},
                {12628, "HYB", 4, "22:40", "22:50", 1},
                {12628, "SBC", 5, "12:00", "Dest", 2},

                // 12955 Mumbai Jaipur SF Express (MMCT -> JP)
                {12955, "MMCT", 1, "Source", "19:05", 0},
                {12955, "BRC", 2, "00:15", "00:25", 1},
                {12955, "ADI", 3, "02:30", "02:45", 1},
                {12955, "JP", 4, "12:00", "Dest", 1},

                // 12956 Jaipur Mumbai SF Express (JP -> MMCT)
                {12956, "JP", 1, "Source", "14:00", 0},
                {12956, "ADI", 2, "23:15", "23:30", 0},
                {12956, "BRC", 3, "01:35", "01:45", 1},
                {12956, "MMCT", 4, "06:55", "Dest", 1},

                // 12124 Deccan Queen (PUNE -> CSMT)
                {12124, "PUNE", 1, "Source", "07:15", 0},
                {12124, "CSMT", 2, "10:25", "Dest", 0},

                // 12123 Deccan Queen Return (CSMT -> PUNE)
                {12123, "CSMT", 1, "Source", "17:10", 0},
                {12123, "PUNE", 2, "20:25", "Dest", 0},

                // 12009 Mumbai Ahmedabad Shatabdi (MMCT -> ADI)
                {12009, "MMCT", 1, "Source", "06:20", 0},
                {12009, "BRC", 2, "11:10", "11:15", 0},
                {12009, "ADI", 3, "12:40", "Dest", 0},

                // 12010 Ahmedabad Mumbai Shatabdi (ADI -> MMCT)
                {12010, "ADI", 1, "Source", "14:40", 0},
                {12010, "BRC", 2, "16:05", "16:10", 0},
                {12010, "MMCT", 3, "21:25", "Dest", 0},

                // 12213 Yesvantpur Duronto (NDLS -> SBC)
                {12213, "NDLS", 1, "Source", "22:10", 0},
                {12213, "BPL", 2, "07:05", "07:15", 1},
                {12213, "NGP", 3, "13:00", "13:10", 1},
                {12213, "SC", 4, "21:30", "21:40", 1},
                {12213, "SBC", 5, "07:55", "Dest", 2},

                // 12049 Lucknow Shatabdi (NDLS -> LKO)
                {12049, "NDLS", 1, "Source", "06:10", 0},
                {12049, "CNB", 2, "11:20", "11:25", 0},
                {12049, "LKO", 3, "12:55", "Dest", 0},

                // 12050 Lucknow Return Shatabdi (LKO -> NDLS)
                {12050, "LKO", 1, "Source", "15:35", 0},
                {12050, "CNB", 2, "17:00", "17:05", 0},
                {12050, "NDLS", 3, "22:15", "Dest", 0}
        };

        final String insertSql = """
                INSERT OR IGNORE INTO train_schedules (
                    train_no, station_code, stop_order, arrival_time, departure_time, day_offset
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            for (Object[] stop : stops) {
                ps.setInt(1, (Integer) stop[0]);
                ps.setString(2, (String) stop[1]);
                ps.setInt(3, (Integer) stop[2]);
                ps.setString(4, (String) stop[3]);
                ps.setString(5, (String) stop[4]);
                ps.setInt(6, (Integer) stop[5]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
