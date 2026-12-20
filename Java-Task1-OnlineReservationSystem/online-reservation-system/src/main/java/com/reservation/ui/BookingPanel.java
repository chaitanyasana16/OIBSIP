package com.reservation.ui;

import com.reservation.model.Reservation;
import com.reservation.model.Station;
import com.reservation.model.Train;
import com.reservation.model.TrainAvailability;
import com.reservation.model.User;
import com.reservation.service.ReservationService;
import com.reservation.util.Validator;
import com.reservation.util.Validator.ValidationResult;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reservation booking form panel with station-to-station train availability & timings,
 * live train-name auto-population, and centralised validation.
 */
public class BookingPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(BookingPanel.class.getName());

    private static final String[] CLASS_TYPES = {"SL", "3A", "2A", "1A", "CC"};
    private static final String[] TABLE_COLUMNS = {"Train No", "Train Name", "Departure", "Arrival", "Day"};
    private static final Color COLOR_ERROR = new Color(176, 0, 32);
    private static final Color COLOR_OK = new Color(22, 101, 52);
    private static final Color COLOR_MUTED = new Color(95, 95, 95);

    private final transient ReservationService reservationService;
    private final transient User loggedInUser;

    private final JTextField passengerNameField = new JTextField(24);
    private final JComboBox<Station> sourceCombo = new JComboBox<>();
    private final JComboBox<Station> destinationCombo = new JComboBox<>();
    private final JTextField trainNoField = new JTextField(12);
    private final JTextField trainNameField = new JTextField(24);
    private final JTextField timingField = new JTextField(24);
    private final JComboBox<String> classTypeCombo = new JComboBox<>(CLASS_TYPES);
    private final JTextField journeyDateField = new JTextField(14);
    private final JButton bookButton = new JButton("Book");
    private final JButton clearButton = new JButton("Clear");

    private final JLabel availabilityStatusLabel = new JLabel("Select source and destination to view available trains.");
    private final DefaultTableModel availabilityTableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable availabilityTable = new JTable(availabilityTableModel);
    private transient List<TrainAvailability> currentAvailableTrains = new ArrayList<>();

    private boolean stationsLoading = true;
    private transient SwingWorker<?, Void> activeTrainLookup;
    private transient SwingWorker<List<TrainAvailability>, Void> activeAvailabilityLookup;

    public BookingPanel(ReservationService reservationService, User loggedInUser) {
        this.reservationService = reservationService;
        this.loggedInUser = loggedInUser;
        initUi();
        loadStationsAsync();
    }

    public JButton getDefaultButton() {
        return bookButton;
    }

    private void initUi() {
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(14, 18, 12, 18));

        // Top booking form
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.anchor = GridBagConstraints.WEST;

        // Passenger Name
        JLabel passengerLabel = new JLabel("Passenger Name:");
        passengerLabel.setDisplayedMnemonic(KeyEvent.VK_P);
        passengerLabel.setLabelFor(passengerNameField);
        passengerNameField.setToolTipText("Letters and spaces only, 2 to 50 characters");

        // Source & Destination
        JLabel sourceLabel = new JLabel("Source Station:");
        sourceLabel.setDisplayedMnemonic(KeyEvent.VK_S);
        sourceLabel.setLabelFor(sourceCombo);
        sourceCombo.setToolTipText("Select departure station to view available trains");
        sourceCombo.addActionListener(e -> {
            if (!stationsLoading) {
                refreshAvailableTrainsAsync();
                lookupTrainNameAsync();
            }
        });

        JLabel destLabel = new JLabel("Destination Station:");
        destLabel.setDisplayedMnemonic(KeyEvent.VK_E);
        destLabel.setLabelFor(destinationCombo);
        destinationCombo.setToolTipText("Select arrival station (must differ from source)");
        destinationCombo.addActionListener(e -> {
            if (!stationsLoading) {
                refreshAvailableTrainsAsync();
                lookupTrainNameAsync();
            }
        });

        // Train Number (numeric only, up to 5 digits)
        JLabel trainNoLabel = new JLabel("Train Number:");
        trainNoLabel.setDisplayedMnemonic(KeyEvent.VK_T);
        trainNoLabel.setLabelFor(trainNoField);
        trainNoField.setToolTipText("Click a train in the table below or enter a 3 to 5 digit train number");
        applyNumericFilter(trainNoField, 5);
        trainNoField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                lookupTrainNameAsync();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                lookupTrainNameAsync();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                lookupTrainNameAsync();
            }
        });

        // Train Name (read-only)
        JLabel trainNameLabel = new JLabel("Train Name:");
        trainNameLabel.setLabelFor(trainNameField);
        trainNameField.setEditable(false);
        trainNameField.setFocusable(false);
        trainNameField.setBackground(new Color(242, 244, 247));
        trainNameField.setToolTipText("Auto-populated from selected train or train number");

        // Timing (read-only)
        JLabel timingLabel = new JLabel("Train Timing:");
        timingLabel.setLabelFor(timingField);
        timingField.setEditable(false);
        timingField.setFocusable(false);
        timingField.setBackground(new Color(242, 244, 247));
        timingField.setToolTipText("Scheduled departure and arrival times between selected stations");

        // Class Type
        JLabel classLabel = new JLabel("Class Type:");
        classLabel.setDisplayedMnemonic(KeyEvent.VK_C);
        classLabel.setLabelFor(classTypeCombo);
        classTypeCombo.setToolTipText("Select travel class");

        // Date of Journey
        JLabel dateLabel = new JLabel("Date of Journey:");
        dateLabel.setDisplayedMnemonic(KeyEvent.VK_D);
        dateLabel.setLabelFor(journeyDateField);
        journeyDateField.setToolTipText("Enter journey date in yyyy-MM-dd format");

        JLabel dateHintLabel = new JLabel("Format: yyyy-MM-dd (today to +120 days)");
        dateHintLabel.setForeground(COLOR_MUTED);
        dateHintLabel.setFont(dateHintLabel.getFont().deriveFont(11f));

        int row = 0;
        addRow(form, gbc, row++, passengerLabel, passengerNameField);
        addRow(form, gbc, row++, sourceLabel, sourceCombo);
        addRow(form, gbc, row++, destLabel, destinationCombo);
        addRow(form, gbc, row++, trainNoLabel, trainNoField);
        addRow(form, gbc, row++, trainNameLabel, trainNameField);
        addRow(form, gbc, row++, timingLabel, timingField);
        addRow(form, gbc, row++, classLabel, classTypeCombo);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0.0;
        form.add(dateLabel, gbc);

        JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        datePanel.add(journeyDateField);
        datePanel.add(new JLabel("   "));
        datePanel.add(dateHintLabel);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        form.add(datePanel, gbc);

        add(form, BorderLayout.NORTH);

        // Middle panel: Available trains & timings table
        JPanel availabilityPanel = new JPanel(new BorderLayout(0, 4));
        availabilityPanel.setBorder(BorderFactory.createTitledBorder("Available Trains & Timings (click a row to select)"));

        availabilityStatusLabel.setForeground(COLOR_MUTED);
        availabilityStatusLabel.setBorder(new EmptyBorder(0, 4, 2, 4));
        availabilityPanel.add(availabilityStatusLabel, BorderLayout.NORTH);

        availabilityTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        availabilityTable.setRowHeight(22);
        availabilityTable.getTableHeader().setReorderingAllowed(false);
        availabilityTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selectedRow = availabilityTable.getSelectedRow();
                if (selectedRow >= 0 && selectedRow < currentAvailableTrains.size()) {
                    TrainAvailability selected = currentAvailableTrains.get(selectedRow);
                    trainNoField.setText(String.valueOf(selected.trainNo()));
                    trainNameField.setText(selected.trainName());
                    trainNameField.setForeground(COLOR_OK);
                    timingField.setText(selected.formattedTiming());
                    timingField.setForeground(COLOR_OK);
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(availabilityTable);
        scrollPane.setPreferredSize(new Dimension(600, 125));
        availabilityPanel.add(scrollPane, BorderLayout.CENTER);
        add(availabilityPanel, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bookButton.setMnemonic(KeyEvent.VK_B);
        bookButton.setToolTipText("Validate and book the ticket");
        clearButton.setMnemonic(KeyEvent.VK_R);
        clearButton.setToolTipText("Reset all booking fields");

        bookButton.addActionListener(e -> handleBook());
        clearButton.addActionListener(e -> clearForm());

        buttonPanel.add(clearButton);
        buttonPanel.add(bookButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, JLabel label, java.awt.Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0.0;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void applyNumericFilter(JTextField field, int maxLength) {
        AbstractDocument doc = (AbstractDocument) field.getDocument();
        doc.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                if (string == null) {
                    return;
                }
                String digitsOnly = string.replaceAll("[^0-9]", "");
                if (fb.getDocument().getLength() + digitsOnly.length() <= maxLength) {
                    super.insertString(fb, offset, digitsOnly, attr);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text == null) {
                    super.replace(fb, offset, length, null, attrs);
                    return;
                }
                String digitsOnly = text.replaceAll("[^0-9]", "");
                int currentLen = fb.getDocument().getLength();
                if (currentLen - length + digitsOnly.length() <= maxLength) {
                    super.replace(fb, offset, length, digitsOnly, attrs);
                }
            }
        });
    }

    private void loadStationsAsync() {
        SwingWorker<List<Station>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Station> doInBackground() throws Exception {
                return reservationService.getAllStations();
            }

            @Override
            protected void done() {
                try {
                    List<Station> stations = get();
                    stationsLoading = true;
                    sourceCombo.removeAllItems();
                    destinationCombo.removeAllItems();
                    int defaultSrc = 0;
                    int defaultDst = stations.size() > 1 ? 1 : 0;

                    for (int i = 0; i < stations.size(); i++) {
                        Station station = stations.get(i);
                        sourceCombo.addItem(station);
                        destinationCombo.addItem(station);
                        if ("NDLS".equals(station.code())) {
                            defaultSrc = i;
                        }
                        if ("MMCT".equals(station.code())) {
                            defaultDst = i;
                        }
                    }

                    if (!stations.isEmpty()) {
                        sourceCombo.setSelectedIndex(defaultSrc);
                        destinationCombo.setSelectedIndex(defaultDst);
                    }
                    stationsLoading = false;
                    refreshAvailableTrainsAsync();
                } catch (InterruptedException ex) {
                    stationsLoading = false;
                    Thread.currentThread().interrupt();
                    LOGGER.log(Level.WARNING, "Station loading interrupted", ex);
                } catch (ExecutionException ex) {
                    stationsLoading = false;
                    LOGGER.log(Level.SEVERE, "Failed to load stations", ex.getCause());
                    JOptionPane.showMessageDialog(
                            BookingPanel.this,
                            "Could not load stations from the database.",
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void refreshAvailableTrainsAsync() {
        if (activeAvailabilityLookup != null && !activeAvailabilityLookup.isDone()) {
            activeAvailabilityLookup.cancel(true);
        }

        Station source = (Station) sourceCombo.getSelectedItem();
        Station destination = (Station) destinationCombo.getSelectedItem();
        if (source == null || destination == null) {
            return;
        }
        if (source.code().equals(destination.code())) {
            currentAvailableTrains = List.of();
            availabilityTableModel.setRowCount(0);
            availabilityStatusLabel.setForeground(COLOR_ERROR);
            availabilityStatusLabel.setText("Source and destination must be different.");
            return;
        }

        availabilityStatusLabel.setForeground(COLOR_MUTED);
        availabilityStatusLabel.setText("Searching trains from " + source.code() + " to " + destination.code() + "...");

        activeAvailabilityLookup = new SwingWorker<>() {
            @Override
            protected List<TrainAvailability> doInBackground() throws Exception {
                return reservationService.findAvailableTrains(source.code(), destination.code());
            }

            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    List<TrainAvailability> list = get();
                    currentAvailableTrains = list;
                    availabilityTableModel.setRowCount(0);
                    for (TrainAvailability t : list) {
                        String dayText = t.dayDiff() > 0 ? "Day +" + t.dayDiff() : "Same day";
                        availabilityTableModel.addRow(new Object[]{
                                t.trainNo(),
                                t.trainName(),
                                t.departureTime(),
                                t.arrivalTime(),
                                dayText
                        });
                    }
                    if (list.isEmpty()) {
                        availabilityStatusLabel.setForeground(COLOR_MUTED);
                        availabilityStatusLabel.setText(
                                "No direct scheduled train found from " + source.code() + " to " + destination.code()
                                        + ". Pick another route or enter a valid train number."
                        );
                    } else {
                        availabilityStatusLabel.setForeground(COLOR_OK);
                        availabilityStatusLabel.setText(
                                list.size() + " train(s) available from " + source.code() + " to " + destination.code() + "."
                        );
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    LOGGER.log(Level.SEVERE, "Error loading train availability", ex.getCause());
                    availabilityStatusLabel.setForeground(COLOR_ERROR);
                    availabilityStatusLabel.setText("Could not load train availability.");
                }
            }
        };
        activeAvailabilityLookup.execute();
    }

    private void lookupTrainNameAsync() {
        if (activeTrainLookup != null && !activeTrainLookup.isDone()) {
            activeTrainLookup.cancel(true);
        }

        String text = trainNoField.getText().trim();
        if (text.isEmpty()) {
            trainNameField.setText("");
            trainNameField.setForeground(COLOR_MUTED);
            timingField.setText("");
            timingField.setForeground(COLOR_MUTED);
            return;
        }
        if (text.length() < 3) {
            trainNameField.setText("Enter 3 to 5 digits...");
            trainNameField.setForeground(COLOR_MUTED);
            timingField.setText("");
            return;
        }

        final int trainNo;
        try {
            trainNo = Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            trainNameField.setText("Train not found");
            trainNameField.setForeground(COLOR_ERROR);
            timingField.setText("");
            return;
        }

        Station source = (Station) sourceCombo.getSelectedItem();
        Station destination = (Station) destinationCombo.getSelectedItem();

        record LookupResult(Optional<Train> trainOpt, Optional<TrainAvailability> timingOpt) {
        }

        SwingWorker<LookupResult, Void> worker = new SwingWorker<>() {
            @Override
            protected LookupResult doInBackground() throws Exception {
                Optional<Train> trainOpt = reservationService.findTrainByNumber(trainNo);
                Optional<TrainAvailability> timingOpt = Optional.empty();
                if (trainOpt.isPresent() && source != null && destination != null
                        && !source.code().equals(destination.code())) {
                    timingOpt = reservationService.findScheduleTiming(trainNo, source.code(), destination.code());
                }
                return new LookupResult(trainOpt, timingOpt);
            }

            @Override
            protected void done() {
                if (isCancelled() || !trainNoField.getText().trim().equals(String.valueOf(trainNo))) {
                    return;
                }
                try {
                    LookupResult result = get();
                    if (result.trainOpt().isPresent()) {
                        trainNameField.setText(result.trainOpt().get().trainName());
                        trainNameField.setForeground(COLOR_OK);
                        if (result.timingOpt().isPresent()) {
                            timingField.setText(result.timingOpt().get().formattedTiming());
                            timingField.setForeground(COLOR_OK);
                        } else {
                            timingField.setText("Direct stop not scheduled for this station pair");
                            timingField.setForeground(COLOR_MUTED);
                        }
                    } else {
                        trainNameField.setText("Train not found");
                        trainNameField.setForeground(COLOR_ERROR);
                        timingField.setText("");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    LOGGER.log(Level.SEVERE, "Error looking up train number " + trainNo, ex.getCause());
                    trainNameField.setText("Lookup error");
                    trainNameField.setForeground(COLOR_ERROR);
                }
            }
        };
        activeTrainLookup = worker;
        worker.execute();
    }

    private void handleBook() {
        String passengerName = passengerNameField.getText();
        String trainNoText = trainNoField.getText().trim();
        String classType = (String) classTypeCombo.getSelectedItem();
        String journeyDate = journeyDateField.getText();
        Station source = (Station) sourceCombo.getSelectedItem();
        Station destination = (Station) destinationCombo.getSelectedItem();

        bookButton.setEnabled(false);

        SwingWorker<Optional<Train>, Void> checkWorker = new SwingWorker<>() {
            @Override
            protected Optional<Train> doInBackground() throws Exception {
                if (!trainNoText.matches("^\\d{3,5}$")) {
                    return Optional.empty();
                }
                return reservationService.findTrainByNumber(Integer.parseInt(trainNoText));
            }

            @Override
            protected void done() {
                try {
                    Optional<Train> trainOpt = get();
                    boolean trainExists = trainOpt.isPresent();
                    if (trainExists) {
                        trainNameField.setText(trainOpt.get().trainName());
                        trainNameField.setForeground(COLOR_OK);
                    } else if (trainNoText.matches("^\\d{3,5}$")) {
                        trainNameField.setText("Train not found");
                        trainNameField.setForeground(COLOR_ERROR);
                    }

                    ValidationResult result = Validator.validateBooking(
                            passengerName, trainNoText, trainExists, classType, journeyDate, source, destination
                    );

                    if (!result.isValid()) {
                        bookButton.setEnabled(true);
                        JOptionPane.showMessageDialog(
                                BookingPanel.this,
                                result.toBulletMessage(),
                                "Validation Errors",
                                JOptionPane.WARNING_MESSAGE
                        );
                        focusField(result.firstInvalidField());
                        return;
                    }

                    insertReservationAsync(
                            passengerName,
                            Integer.parseInt(trainNoText),
                            classType,
                            journeyDate,
                            source,
                            destination
                    );
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    bookButton.setEnabled(true);
                } catch (ExecutionException ex) {
                    bookButton.setEnabled(true);
                    LOGGER.log(Level.SEVERE, "Error verifying train number", ex.getCause());
                    JOptionPane.showMessageDialog(
                            BookingPanel.this,
                            "Unable to verify train details. Please try again.",
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        checkWorker.execute();
    }

    private void insertReservationAsync(
            String passengerName,
            int trainNo,
            String classType,
            String journeyDate,
            Station source,
            Station destination
    ) {
        SwingWorker<Reservation, Void> bookWorker = new SwingWorker<>() {
            @Override
            protected Reservation doInBackground() throws Exception {
                return reservationService.bookTicket(
                        passengerName,
                        trainNo,
                        classType,
                        journeyDate,
                        source,
                        destination,
                        loggedInUser.username()
                );
            }

            @Override
            protected void done() {
                bookButton.setEnabled(true);
                try {
                    Reservation reservation = get();
                    String message = String.format(
                            """
                            Reservation Confirmed!

                            PNR: %s
                            Passenger: %s
                            Train: %d - %s
                            Class: %s
                            Journey Date: %s
                            From: %s
                            To: %s
                            Departure: %s
                            Arrival: %s
                            Booked At: %s""",
                            reservation.pnr(),
                            reservation.passengerName(),
                            reservation.trainNo(),
                            reservation.trainName(),
                            reservation.classType(),
                            reservation.journeyDate(),
                            reservation.source(),
                            reservation.destination(),
                            reservation.departureTime(),
                            reservation.arrivalTime(),
                            reservation.bookedAt()
                    );
                    JOptionPane.showMessageDialog(
                            BookingPanel.this,
                            message,
                            "Booking Successful",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    clearForm();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    LOGGER.log(Level.WARNING, "Booking interrupted", ex);
                } catch (ExecutionException ex) {
                    LOGGER.log(Level.SEVERE, "Failed to book reservation", ex.getCause());
                    JOptionPane.showMessageDialog(
                            BookingPanel.this,
                            "Could not complete booking due to a database error. Please try again.",
                            "Booking Failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        bookWorker.execute();
    }

    private void clearForm() {
        passengerNameField.setText("");
        trainNoField.setText("");
        trainNameField.setText("");
        trainNameField.setForeground(COLOR_MUTED);
        timingField.setText("");
        timingField.setForeground(COLOR_MUTED);
        classTypeCombo.setSelectedIndex(0);
        journeyDateField.setText("");
        availabilityTable.clearSelection();
        passengerNameField.requestFocusInWindow();
    }

    private void focusField(String fieldName) {
        if (fieldName == null) {
            return;
        }
        switch (fieldName) {
            case Validator.FIELD_PASSENGER_NAME -> passengerNameField.requestFocusInWindow();
            case Validator.FIELD_TRAIN_NO -> trainNoField.requestFocusInWindow();
            case Validator.FIELD_CLASS_TYPE -> classTypeCombo.requestFocusInWindow();
            case Validator.FIELD_JOURNEY_DATE -> journeyDateField.requestFocusInWindow();
            case Validator.FIELD_SOURCE -> sourceCombo.requestFocusInWindow();
            case Validator.FIELD_DESTINATION -> destinationCombo.requestFocusInWindow();
            default -> passengerNameField.requestFocusInWindow();
        }
    }
}
