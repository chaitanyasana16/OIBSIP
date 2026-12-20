package com.reservation.ui;

import com.reservation.model.Reservation;
import com.reservation.service.ReservationService;
import com.reservation.util.Validator;
import com.reservation.util.Validator.ValidationResult;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.Serial;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ticket cancellation panel allowing lookup by 10-digit PNR and confirmed deletion.
 */
public class CancelPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(CancelPanel.class.getName());

    private final transient ReservationService reservationService;

    private final JTextField pnrInputField = new JTextField(16);
    private final JButton fetchButton = new JButton("Fetch");
    private final JButton cancelButton = new JButton("Confirm Cancellation");

    private final JTextField pnrValue = createReadOnlyField();
    private final JTextField passengerValue = createReadOnlyField();
    private final JTextField trainValue = createReadOnlyField();
    private final JTextField classValue = createReadOnlyField();
    private final JTextField dateValue = createReadOnlyField();
    private final JTextField sourceValue = createReadOnlyField();
    private final JTextField destinationValue = createReadOnlyField();
    private final JTextField timingValue = createReadOnlyField();
    private final JTextField bookedAtValue = createReadOnlyField();
    private final JTextField bookedByValue = createReadOnlyField();

    private String loadedPnr;

    public CancelPanel(ReservationService reservationService) {
        this.reservationService = reservationService;
        initUi();
    }

    public JButton getDefaultButton() {
        return fetchButton;
    }

    private void initUi() {
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(18, 22, 16, 22));

        // Top search bar
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel pnrLabel = new JLabel("Enter PNR:");
        pnrLabel.setDisplayedMnemonic(KeyEvent.VK_N);
        pnrLabel.setLabelFor(pnrInputField);
        pnrInputField.setToolTipText("Enter the 10-digit PNR number to look up");

        fetchButton.setMnemonic(KeyEvent.VK_F);
        fetchButton.setToolTipText("Fetch reservation details for the entered PNR");
        fetchButton.addActionListener(e -> handleFetch());

        searchPanel.add(pnrLabel);
        searchPanel.add(pnrInputField);
        searchPanel.add(fetchButton);
        add(searchPanel, BorderLayout.NORTH);

        // Read-only reservation details
        JPanel detailsPanel = new JPanel(new GridBagLayout());
        detailsPanel.setBorder(BorderFactory.createTitledBorder("Reservation Details"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addDetailRow(detailsPanel, gbc, row++, "PNR:", pnrValue);
        addDetailRow(detailsPanel, gbc, row++, "Passenger:", passengerValue);
        addDetailRow(detailsPanel, gbc, row++, "Train:", trainValue);
        addDetailRow(detailsPanel, gbc, row++, "Class:", classValue);
        addDetailRow(detailsPanel, gbc, row++, "Journey Date:", dateValue);
        addDetailRow(detailsPanel, gbc, row++, "Source:", sourceValue);
        addDetailRow(detailsPanel, gbc, row++, "Destination:", destinationValue);
        addDetailRow(detailsPanel, gbc, row++, "Timing:", timingValue);
        addDetailRow(detailsPanel, gbc, row++, "Booked At:", bookedAtValue);
        addDetailRow(detailsPanel, gbc, row, "Booked By:", bookedByValue);

        add(detailsPanel, BorderLayout.CENTER);

        // Action button
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        cancelButton.setMnemonic(KeyEvent.VK_C);
        cancelButton.setEnabled(false);
        cancelButton.setToolTipText("Cancel the fetched reservation");
        cancelButton.addActionListener(e -> handleConfirmCancel());
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private JTextField createReadOnlyField() {
        JTextField field = new JTextField(26);
        field.setEditable(false);
        field.setFocusable(false);
        field.setBackground(new Color(242, 244, 247));
        return field;
    }

    private void addDetailRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0.0;
        panel.add(new JLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void handleFetch() {
        String pnrText = pnrInputField.getText();
        ValidationResult result = Validator.validatePnr(pnrText);
        if (!result.isValid()) {
            clearDetails();
            JOptionPane.showMessageDialog(
                    this,
                    result.toBulletMessage(),
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE
            );
            pnrInputField.requestFocusInWindow();
            return;
        }

        String trimmedPnr = pnrText.trim();
        fetchButton.setEnabled(false);
        cancelButton.setEnabled(false);

        SwingWorker<Optional<Reservation>, Void> worker = new SwingWorker<>() {
            @Override
            protected Optional<Reservation> doInBackground() throws Exception {
                return reservationService.findReservationByPnr(trimmedPnr);
            }

            @Override
            protected void done() {
                fetchButton.setEnabled(true);
                try {
                    Optional<Reservation> resOpt = get();
                    if (resOpt.isPresent()) {
                        populateDetails(resOpt.get());
                        loadedPnr = resOpt.get().pnr();
                        cancelButton.setEnabled(true);
                    } else {
                        clearDetails();
                        JOptionPane.showMessageDialog(
                                CancelPanel.this,
                                "No reservation found for PNR " + trimmedPnr + ".",
                                "PNR Not Found",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                        pnrInputField.requestFocusInWindow();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    LOGGER.log(Level.WARNING, "PNR lookup interrupted", ex);
                } catch (ExecutionException ex) {
                    clearDetails();
                    LOGGER.log(Level.SEVERE, "Database error while fetching PNR " + trimmedPnr, ex.getCause());
                    JOptionPane.showMessageDialog(
                            CancelPanel.this,
                            "Unable to fetch reservation details. Please try again.",
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void handleConfirmCancel() {
        if (loadedPnr == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to cancel PNR " + loadedPnr + "?",
                "Confirm Cancellation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        final String pnrToCancel = loadedPnr;
        fetchButton.setEnabled(false);
        cancelButton.setEnabled(false);

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return reservationService.cancelReservation(pnrToCancel);
            }

            @Override
            protected void done() {
                fetchButton.setEnabled(true);
                try {
                    boolean deleted = get();
                    if (deleted) {
                        JOptionPane.showMessageDialog(
                                CancelPanel.this,
                                "Cancelled successfully",
                                "Cancellation Complete",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                        clearForm();
                    } else {
                        JOptionPane.showMessageDialog(
                                CancelPanel.this,
                                "Reservation for PNR " + pnrToCancel + " was already removed.",
                                "Not Found",
                                JOptionPane.WARNING_MESSAGE
                        );
                        clearForm();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    LOGGER.log(Level.WARNING, "Cancellation interrupted", ex);
                } catch (ExecutionException ex) {
                    LOGGER.log(Level.SEVERE, "Database error cancelling PNR " + pnrToCancel, ex.getCause());
                    cancelButton.setEnabled(true);
                    JOptionPane.showMessageDialog(
                            CancelPanel.this,
                            "Unable to cancel reservation due to a database error. Please try again.",
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void populateDetails(Reservation r) {
        pnrValue.setText(r.pnr());
        passengerValue.setText(r.passengerName());
        trainValue.setText(r.trainNo() + " - " + r.trainName());
        classValue.setText(r.classType());
        dateValue.setText(r.journeyDate());
        sourceValue.setText(r.source());
        destinationValue.setText(r.destination());
        String timingText = (r.departureTime() == null || r.departureTime().isBlank())
                ? "Not available"
                : r.departureTime() + " -> " + r.arrivalTime();
        timingValue.setText(timingText);
        bookedAtValue.setText(r.bookedAt());
        bookedByValue.setText(r.bookedBy());
    }

    private void clearDetails() {
        loadedPnr = null;
        pnrValue.setText("");
        passengerValue.setText("");
        trainValue.setText("");
        classValue.setText("");
        dateValue.setText("");
        sourceValue.setText("");
        destinationValue.setText("");
        timingValue.setText("");
        bookedAtValue.setText("");
        bookedByValue.setText("");
        cancelButton.setEnabled(false);
    }

    private void clearForm() {
        pnrInputField.setText("");
        clearDetails();
        pnrInputField.requestFocusInWindow();
    }
}
