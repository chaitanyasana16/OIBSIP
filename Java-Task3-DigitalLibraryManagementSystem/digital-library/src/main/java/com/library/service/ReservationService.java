package com.library.service;

import com.library.config.AppProperties;
import com.library.domain.Book;
import com.library.domain.LoanStatus;
import com.library.domain.Reservation;
import com.library.domain.ReservationStatus;
import com.library.domain.User;
import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Business logic for FIFO advance-booking reservations and hold-expiry management.
 */
@Service
public class ReservationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReservationService.class);
    private static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(ReservationStatus.WAITING, ReservationStatus.READY);

    private final ReservationRepository reservationRepository;
    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final AppProperties appProperties;
    private final Clock clock;

    public ReservationService(
            ReservationRepository reservationRepository,
            BookRepository bookRepository,
            LoanRepository loanRepository,
            AppProperties appProperties,
            Clock clock
    ) {
        this.reservationRepository = reservationRepository;
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    /**
     * Places a FIFO reservation for a book only when {@code availableQuantity == 0}.
     */
    @Transactional
    public Reservation reserveBook(Long bookId, User member) {
        Book book = bookRepository.findByIdForUpdate(bookId)
                .orElseThrow(() -> new NotFoundException("Book not found: " + bookId));

        if (book.getAvailableQuantity() > 0) {
            throw new BusinessRuleException("Copies are currently available. Please issue the book directly.");
        }
        if (loanRepository.existsByMemberIdAndBookIdAndStatus(member.getId(), bookId, LoanStatus.ACTIVE)) {
            throw new BusinessRuleException("You already have an active loan for this book.");
        }
        if (reservationRepository.existsByMemberIdAndBookIdAndStatusIn(member.getId(), bookId, ACTIVE_STATUSES)) {
            throw new BusinessRuleException("You already have an active reservation for this book.");
        }

        Reservation reservation = new Reservation(
                book,
                member,
                Instant.now(clock),
                ReservationStatus.WAITING
        );
        return reservationRepository.save(reservation);
    }

    /**
     * Cancels a member's own reservation. If it was holding a READY copy, promotes the next
     * WAITING reservation or releases the copy back to {@code availableQuantity}.
     */
    @Transactional
    public void cancelReservation(Long reservationId, User member) {
        Reservation reservation = reservationRepository.findById(Objects.requireNonNull(reservationId, "reservationId must not be null"))
                .orElseThrow(() -> new NotFoundException("Reservation not found: " + reservationId));

        if (!reservation.getMember().getId().equals(member.getId())) {
            throw new BusinessRuleException("You can only cancel your own reservations.");
        }
        if (!ACTIVE_STATUSES.contains(reservation.getStatus())) {
            throw new BusinessRuleException("Only active reservations can be cancelled.");
        }

        boolean wasReady = reservation.getStatus() == ReservationStatus.READY;
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setHoldExpiresAt(null);
        reservationRepository.save(reservation);

        if (wasReady) {
            Book book = bookRepository.findByIdForUpdate(reservation.getBook().getId())
                    .orElseThrow(() -> new NotFoundException("Book not found"));
            promoteNextOrReleaseCopy(book);
        }
    }

    /**
     * Called when a copy is returned: promotes the oldest WAITING reservation to READY
     * with a 48-hour hold, or increments {@code availableQuantity} if no one is waiting.
     */
    @Transactional
    public Optional<Reservation> promoteNextOrReleaseCopy(Book lockedBook) {
        Optional<Reservation> nextOpt = reservationRepository
                .findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(lockedBook.getId(), ReservationStatus.WAITING);

        if (nextOpt.isPresent()) {
            Reservation next = nextOpt.get();
            next.setStatus(ReservationStatus.READY);
            next.setHoldExpiresAt(Instant.now(clock).plus(Duration.ofHours(appProperties.getHoldHours())));
            return Optional.of(reservationRepository.save(next));
        }

        lockedBook.setAvailableQuantity(lockedBook.getAvailableQuantity() + 1);
        bookRepository.save(lockedBook);
        return Optional.empty();
    }

    /**
     * Hourly scheduled job expiring overdue READY holds and promoting the next queued member.
     */
    @Scheduled(fixedRate = 3_600_000L)
    @Transactional
    public int expireOverdueHolds() {
        Instant now = Instant.now(clock);
        List<Reservation> expiredList = reservationRepository
                .findByStatusAndHoldExpiresAtBefore(ReservationStatus.READY, now);

        for (Reservation expired : expiredList) {
            expired.setStatus(ReservationStatus.EXPIRED);
            expired.setHoldExpiresAt(null);
            reservationRepository.save(expired);

            Book book = bookRepository.findByIdForUpdate(expired.getBook().getId())
                    .orElseThrow(() -> new NotFoundException("Book not found"));
            promoteNextOrReleaseCopy(book);
        }

        if (!expiredList.isEmpty()) {
            LOGGER.info("Expired {} overdue reservation hold(s).", expiredList.size());
        }
        return expiredList.size();
    }

    @Transactional
    public List<Reservation> getMemberReservations(Long memberId) {
        expireOverdueHolds();
        return reservationRepository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId);
    }

    /**
     * Computes 1-based queue position for a WAITING reservation.
     */
    public int getQueuePosition(Reservation reservation) {
        if (reservation.getStatus() != ReservationStatus.WAITING) {
            return 0;
        }
        List<Reservation> waiting = reservationRepository
                .findByBookIdAndStatusOrderByCreatedAtAscIdAsc(reservation.getBook().getId(), ReservationStatus.WAITING);
        for (int i = 0; i < waiting.size(); i++) {
            if (waiting.get(i).getId().equals(reservation.getId())) {
                return i + 1;
            }
        }
        return 0;
    }

    public boolean hasActiveReservation(Long memberId, Long bookId) {
        return reservationRepository.existsByMemberIdAndBookIdAndStatusIn(memberId, bookId, ACTIVE_STATUSES);
    }

    public Optional<Reservation> findReadyHoldForMember(Long bookId, Long memberId) {
        return reservationRepository.findFirstByBookIdAndMemberIdAndStatus(bookId, memberId, ReservationStatus.READY);
    }
}
