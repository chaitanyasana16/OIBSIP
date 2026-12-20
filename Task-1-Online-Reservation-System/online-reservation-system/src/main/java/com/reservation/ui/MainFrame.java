package com.reservation.ui;

import com.reservation.model.User;
import com.reservation.service.AuthService;
import com.reservation.service.ReservationService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.io.Serial;

/**
 * Main application window containing Book Ticket and Cancel Ticket tabs,
 * a Logout action, and a status bar displaying the logged-in user.
 */
public class MainFrame extends JFrame {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient AuthService authService;
    private final transient ReservationService reservationService;
    private final transient User loggedInUser;

    public MainFrame(User loggedInUser, AuthService authService, ReservationService reservationService) {
        super("Online Reservation System");
        this.loggedInUser = loggedInUser;
        this.authService = authService;
        this.reservationService = reservationService;
        initUi();
    }

    private void initUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new java.awt.Dimension(740, 620));

        JPanel root = new JPanel(new BorderLayout(0, 0));

        // Top bar with title and Logout button
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(new EmptyBorder(10, 16, 8, 16));

        JLabel title = new JLabel("Online Reservation System");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        topBar.add(title, BorderLayout.WEST);

        JButton logoutButton = new JButton("Logout");
        logoutButton.setMnemonic(KeyEvent.VK_O);
        logoutButton.setToolTipText("Sign out and return to the login screen");
        logoutButton.addActionListener(e -> handleLogout());

        JPanel logoutWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        logoutWrapper.add(logoutButton);
        topBar.add(logoutWrapper, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // Tabs
        BookingPanel bookingPanel = new BookingPanel(reservationService, loggedInUser);
        CancelPanel cancelPanel = new CancelPanel(reservationService);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setBorder(new EmptyBorder(4, 12, 8, 12));
        tabbedPane.addTab("Book Ticket", bookingPanel);
        tabbedPane.addTab("Cancel Ticket", cancelPanel);

        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 0) {
                getRootPane().setDefaultButton(bookingPanel.getDefaultButton());
            } else {
                getRootPane().setDefaultButton(cancelPanel.getDefaultButton());
            }
        });

        root.add(tabbedPane, BorderLayout.CENTER);

        // Status bar
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 210, 210)),
                new EmptyBorder(6, 16, 6, 16)
        ));
        JLabel userStatus = new JLabel("Logged in as: " + loggedInUser.username());
        statusBar.add(userStatus, BorderLayout.WEST);
        root.add(statusBar, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(bookingPanel.getDefaultButton());
        pack();
        setLocationRelativeTo(null);
    }

    private void handleLogout() {
        LoginFrame loginFrame = new LoginFrame(authService, reservationService);
        loginFrame.setVisible(true);
        dispose();
    }
}
