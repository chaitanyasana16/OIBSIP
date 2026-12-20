package com.reservation;

import com.reservation.dao.ReservationDao;
import com.reservation.dao.StationDao;
import com.reservation.dao.TrainDao;
import com.reservation.dao.UserDao;
import com.reservation.db.DatabaseInitializer;
import com.reservation.db.DatabaseManager;
import com.reservation.service.AuthService;
import com.reservation.service.ReservationService;
import com.reservation.ui.LoginFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Application entry point.
 * Sets the system Look and Feel, initializes the SQLite database off the EDT,
 * wires dependencies, and launches {@link LoginFrame} on the Event Dispatch Thread.
 */
public final class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    private Main() {
        // Entry point class
    }

    public static void main(String[] args) {
        // Initialize SQLite schema and seed data on the main thread (off the Swing EDT).
        DatabaseManager dbManager = new DatabaseManager();
        DatabaseInitializer initializer = new DatabaseInitializer(dbManager);
        try {
            initializer.initialize();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed to initialize SQLite database", ex);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null,
                    "Unable to initialize the reservation database.\nPlease check file permissions and try again.",
                    "Startup Error",
                    JOptionPane.ERROR_MESSAGE
            ));
            return;
        }

        // Wire layered dependencies.
        UserDao userDao = new UserDao(dbManager);
        TrainDao trainDao = new TrainDao(dbManager);
        StationDao stationDao = new StationDao(dbManager);
        ReservationDao reservationDao = new ReservationDao(dbManager);

        AuthService authService = new AuthService(userDao);
        ReservationService reservationService = new ReservationService(trainDao, stationDao, reservationDao);

        // Launch GUI on the Event Dispatch Thread.
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                LOGGER.log(Level.WARNING, "Could not apply system look and feel; using default.", ex);
            }
            LoginFrame loginFrame = new LoginFrame(authService, reservationService);
            loginFrame.setVisible(true);
        });
    }
}
