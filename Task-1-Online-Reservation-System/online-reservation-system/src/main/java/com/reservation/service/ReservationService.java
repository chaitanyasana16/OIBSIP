package com.reservation.service;

import com.reservation.dao.ReservationDao;
import com.reservation.dao.StationDao;
import com.reservation.dao.TrainDao;
import com.reservation.model.Reservation;
import com.reservation.model.Station;
import com.reservation.model.Train;
import com.reservation.model.TrainAvailability;
import com.reservation.util.PnrGenerator;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Business logic layer for train lookup, route availability/timings, station loading,
 * ticket booking, and cancellation.
 */
public class ReservationService {

    private static final Logger LOGGER = Logger.getLogger(ReservationService.class.getName());
    private static final int MAX_PNR_ATTEMPTS = 5;
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TrainDao trainDao;
    private final StationDao stationDao;
    private final ReservationDao reservationDao;

    public ReservationService(TrainDao trainDao, StationDao stationDao, ReservationDao reservationDao) {
        this.trainDao = trainDao;
        this.stationDao = stationDao;
        this.reservationDao = reservationDao;
    }

    /**
     * Loads all stations sorted by name.
     */
    public List<Station> getAllStations() throws SQLException {
        return stationDao.findAll();
    }

    /**
     * Finds a train by number.
     */
    public Optional<Train> findTrainByNumber(int trainNo) throws SQLException {
        return trainDao.findByTrainNo(trainNo);
    }

    /**
     * Finds all trains running from {@code sourceCode} to {@code destinationCode} with timings.
     */
    public List<TrainAvailability> findAvailableTrains(String sourceCode, String destinationCode) throws SQLException {
        return trainDao.findAvailableTrains(sourceCode, destinationCode);
    }

    /**
     * Finds departure/arrival timing for a specific train between two stations.
     */
    public Optional<TrainAvailability> findScheduleTiming(int trainNo, String sourceCode, String destinationCode)
            throws SQLException {
        return trainDao.findScheduleTiming(trainNo, sourceCode, destinationCode);
    }

    /**
     * Creates and persists a reservation with a unique 10-digit PNR.
     * Retries up to 5 times if a UNIQUE/PRIMARY KEY collision occurs on {@code pnr}.
     */
    public Reservation bookTicket(
            String passengerName,
            int trainNo,
            String classType,
            String journeyDate,
            Station source,
            Station destination,
            String bookedBy
    ) throws SQLException {
        Train train = trainDao.findByTrainNo(trainNo)
                .orElseThrow(() -> new IllegalArgumentException("Train number " + trainNo + " was not found."));

        Optional<TrainAvailability> timingOpt =
                trainDao.findScheduleTiming(trainNo, source.code(), destination.code());
        String departureTime = timingOpt.map(TrainAvailability::departureTime).orElse("As per timetable");
        String arrivalTime = timingOpt.map(t ->
                t.dayDiff() > 0 ? t.arrivalTime() + " (+" + t.dayDiff() + "d)" : t.arrivalTime()
        ).orElse("As per timetable");

        String bookedAt = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        String sourceDisplay = source.toString();
        String destinationDisplay = destination.toString();
        String trimmedPassenger = passengerName.trim();

        for (int attempt = 1; attempt <= MAX_PNR_ATTEMPTS; attempt++) {
            String pnr = PnrGenerator.generate();
            Reservation reservation = new Reservation(
                    pnr,
                    trimmedPassenger,
                    train.trainNo(),
                    train.trainName(),
                    classType,
                    journeyDate.trim(),
                    sourceDisplay,
                    destinationDisplay,
                    departureTime,
                    arrivalTime,
                    bookedAt,
                    bookedBy
            );
            try {
                reservationDao.insert(reservation);
                return reservation;
            } catch (SQLException ex) {
                if (isUniqueConstraintViolation(ex) && attempt < MAX_PNR_ATTEMPTS) {
                    LOGGER.log(Level.WARNING, "PNR collision detected on attempt {0}; retrying.", attempt);
                    continue;
                }
                throw ex;
            }
        }

        throw new SQLException("Could not generate a unique PNR after " + MAX_PNR_ATTEMPTS + " attempts.");
    }

    /**
     * Looks up a reservation by its 10-digit PNR.
     */
    public Optional<Reservation> findReservationByPnr(String pnr) throws SQLException {
        return reservationDao.findByPnr(pnr.trim());
    }

    /**
     * Cancels (deletes) a reservation by PNR.
     *
     * @return {@code true} if the reservation existed and was deleted
     */
    public boolean cancelReservation(String pnr) throws SQLException {
        return reservationDao.deleteByPnr(pnr.trim());
    }

    private boolean isUniqueConstraintViolation(SQLException ex) {
        String message = ex.getMessage();
        if (ex.getErrorCode() != 19 || message == null) {
            return false;
        }
        String upper = message.toUpperCase();
        return upper.contains("UNIQUE") || upper.contains("PRIMARY KEY");
    }
}
