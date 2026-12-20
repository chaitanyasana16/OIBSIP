package com.reservation.ui;

import com.reservation.model.User;
import com.reservation.service.AuthService;
import com.reservation.service.ReservationService;
import com.reservation.util.Validator;
import com.reservation.util.Validator.ValidationResult;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.Serial;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Login window with PBKDF2-backed authentication and 10-second lockout after 3 failures.
 */
public class LoginFrame extends JFrame {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(LoginFrame.class.getName());

    private static final int MAX_FAILED_ATTEMPTS = 3;
    private static final int LOCKOUT_SECONDS = 10;

    private final transient AuthService authService;
    private final transient ReservationService reservationService;

    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton loginButton = new JButton("Login");
    private final JButton exitButton = new JButton("Exit");
    private final JLabel statusLabel = new JLabel(" ");

    private int failedAttempts = 0;
    private int lockoutSecondsRemaining = 0;
    private Timer lockoutTimer;

    public LoginFrame(AuthService authService, ReservationService reservationService) {
        super("Online Reservation System - Login");
        this.authService = authService;
        this.reservationService = reservationService;
        initUi();
    }

    private void initUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(20, 24, 16, 24));

        // Title header
        JLabel titleLabel = new JLabel("Online Reservation System");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 18f));
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        JLabel subtitleLabel = new JLabel("Please sign in to continue");
        subtitleLabel.setForeground(new Color(90, 90, 90));
        subtitleLabel.setHorizontalAlignment(JLabel.CENTER);

        JPanel headerPanel = new JPanel(new BorderLayout(0, 4));
        headerPanel.add(titleLabel, BorderLayout.NORTH);
        headerPanel.add(subtitleLabel, BorderLayout.CENTER);
        root.add(headerPanel, BorderLayout.NORTH);

        // Form fields
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(8, 0, 4, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel userLabel = new JLabel("Username:");
        userLabel.setDisplayedMnemonic(KeyEvent.VK_U);
        userLabel.setLabelFor(usernameField);
        usernameField.setToolTipText("Enter your username (demo: admin)");

        JLabel passLabel = new JLabel("Password:");
        passLabel.setDisplayedMnemonic(KeyEvent.VK_P);
        passLabel.setLabelFor(passwordField);
        passwordField.setToolTipText("Enter your password");

        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(userLabel, gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0.0;
        formPanel.add(passLabel, gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(passwordField, gbc);

        root.add(formPanel, BorderLayout.CENTER);

        // Status & buttons
        JPanel southPanel = new JPanel(new BorderLayout(0, 6));
        statusLabel.setHorizontalAlignment(JLabel.CENTER);
        statusLabel.setForeground(new Color(176, 0, 32));
        southPanel.add(statusLabel, BorderLayout.NORTH);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        loginButton.setMnemonic(KeyEvent.VK_L);
        loginButton.setToolTipText("Sign in to the reservation system");
        exitButton.setMnemonic(KeyEvent.VK_X);
        exitButton.setToolTipText("Close the application");

        loginButton.addActionListener(e -> handleLogin());
        exitButton.addActionListener(e -> dispose());

        buttonPanel.add(loginButton);
        buttonPanel.add(exitButton);
        southPanel.add(buttonPanel, BorderLayout.SOUTH);

        root.add(southPanel, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(loginButton);
        pack();
        setLocationRelativeTo(null);
    }

    private void handleLogin() {
        if (lockoutSecondsRemaining > 0) {
            return;
        }

        String username = usernameField.getText();
        char[] password = passwordField.getPassword();

        ValidationResult result = Validator.validateLogin(username, password);
        if (!result.isValid()) {
            Arrays.fill(password, '\0');
            JOptionPane.showMessageDialog(this, result.toBulletMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
            focusField(result.firstInvalidField());
            return;
        }

        setLoginBusy(true);
        statusLabel.setForeground(new Color(80, 80, 80));
        statusLabel.setText("Authenticating...");

        SwingWorker<Optional<User>, Void> worker = new SwingWorker<>() {
            @Override
            protected Optional<User> doInBackground() throws Exception {
                return authService.authenticate(username, password);
            }

            @Override
            protected void done() {
                Arrays.fill(password, '\0');
                setLoginBusy(false);
                try {
                    Optional<User> authenticatedUser = get();
                    if (authenticatedUser.isPresent()) {
                        failedAttempts = 0;
                        statusLabel.setText(" ");
                        MainFrame mainFrame = new MainFrame(authenticatedUser.get(), authService, reservationService);
                        mainFrame.setVisible(true);
                        dispose();
                    } else {
                        handleInvalidLogin();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    LOGGER.log(Level.WARNING, "Login interrupted", ex);
                    statusLabel.setForeground(new Color(176, 0, 32));
                    statusLabel.setText("Login cancelled.");
                } catch (ExecutionException ex) {
                    LOGGER.log(Level.SEVERE, "Database error during login", ex.getCause());
                    statusLabel.setForeground(new Color(176, 0, 32));
                    statusLabel.setText("Unable to connect to database.");
                    JOptionPane.showMessageDialog(
                            LoginFrame.this,
                            "A database error occurred while signing in. Please try again.",
                            "System Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void handleInvalidLogin() {
        failedAttempts++;
        passwordField.setText("");
        statusLabel.setForeground(new Color(176, 0, 32));

        JOptionPane.showMessageDialog(
                this,
                "Access Denied: invalid username or password",
                "Login Failed",
                JOptionPane.ERROR_MESSAGE
        );

        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            startLockout();
        } else {
            int remaining = MAX_FAILED_ATTEMPTS - failedAttempts;
            statusLabel.setText("Invalid credentials. " + remaining + " attempt(s) remaining.");
            usernameField.requestFocusInWindow();
        }
    }

    private void startLockout() {
        lockoutSecondsRemaining = LOCKOUT_SECONDS;
        loginButton.setEnabled(false);
        usernameField.setEnabled(false);
        passwordField.setEnabled(false);
        updateLockoutLabel();

        lockoutTimer = new Timer(1000, e -> {
            lockoutSecondsRemaining--;
            if (lockoutSecondsRemaining <= 0) {
                lockoutTimer.stop();
                failedAttempts = 0;
                loginButton.setEnabled(true);
                usernameField.setEnabled(true);
                passwordField.setEnabled(true);
                statusLabel.setText(" ");
                usernameField.requestFocusInWindow();
            } else {
                updateLockoutLabel();
            }
        });
        lockoutTimer.start();
    }

    private void updateLockoutLabel() {
        statusLabel.setText("Too many failed attempts. Try again in " + lockoutSecondsRemaining + "s.");
    }

    private void setLoginBusy(boolean busy) {
        if (lockoutSecondsRemaining == 0) {
            loginButton.setEnabled(!busy);
            usernameField.setEnabled(!busy);
            passwordField.setEnabled(!busy);
        }
    }

    private void focusField(String fieldName) {
        if (Validator.FIELD_PASSWORD.equals(fieldName)) {
            passwordField.requestFocusInWindow();
        } else {
            usernameField.requestFocusInWindow();
        }
    }
}
