package com.library.service;

import com.library.config.AppProperties;
import com.library.domain.Book;
import com.library.domain.Fine;
import com.library.domain.Loan;
import com.library.domain.LoanStatus;
import com.library.domain.Reservation;
import com.library.domain.ReservationStatus;
import com.library.domain.User;
import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Business logic for issuing and returning books under pessimistic locking to prevent over-issuing.
 */
@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationService reservationService;
    private final FineService fineService;
    private final AppProperties appProperties;
    private final Clock clock;

    public LoanService(
            LoanRepository loanRepository,
            BookRepository bookRepository,
            ReservationRepository reservationRepository,
            ReservationService reservationService,
            FineService fineService,
            AppProperties appProperties,
            Clock clock
    ) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.reservationRepository = reservationRepository;
        this.reservationService = reservationService;
        this.fineService = fineService;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    /**
     * Issues a book copy to {@code member}, enforcing all borrowing limits and FIFO holds.
     */
    @Transactional
    public Loan issueBook(Long bookId, User member) {
        // Lazily clear expired holds before deciding availability.
        reservationService.expireOverdueHolds();

        LocalDate today = LocalDate.now(clock);

        // Enforce member eligibility rules
        long activeCount = loanRepository.countByMemberIdAndStatus(member.getId(), LoanStatus.ACTIVE);
        if (activeCount >= appProperties.getMaxActiveLoans()) {
            throw new BusinessRuleException(
                    "Maximum active loan limit reached (" + appProperties.getMaxActiveLoans() + "). Return a book first."
            );
        }
        if (loanRepository.existsByMemberIdAndBookIdAndStatus(member.getId(), bookId, LoanStatus.ACTIVE)) {
            throw new BusinessRuleException("You already have an active loan for this book.");
        }
        if (loanRepository.existsByMemberIdAndStatusAndDueDateBefore(member.getId(), LoanStatus.ACTIVE, today)) {
            throw new BusinessRuleException("Borrowing is blocked while you have an overdue active loan.");
        }
        BigDecimal unpaidFines = fineService.getUnpaidTotalForMember(member.getId());
        if (unpaidFines.compareTo(appProperties.getMaxUnpaidFine()) > 0) {
            throw new BusinessRuleException(
                    "Borrowing is blocked because your unpaid fines (₹" + unpaidFines
                            + ") exceed ₹" + appProperties.getMaxUnpaidFine() + "."
            );
        }

        // Lock book row to guarantee concurrent requests never oversell the last copy.
        Book book = bookRepository.findByIdForUpdate(bookId)
                .orElseThrow(() -> new NotFoundException("Book not found: " + bookId));

        Optional<Reservation> readyHold = reservationRepository
                .findFirstByBookIdAndMemberIdAndStatus(bookId, member.getId(), ReservationStatus.READY);

        if (readyHold.isPresent()) {
            // Consume the held copy without modifying availableQuantity.
            Reservation reservation = readyHold.get();
            reservation.setStatus(ReservationStatus.FULFILLED);
            reservation.setHoldExpiresAt(null);
            reservationRepository.save(reservation);
        } else {
            if (book.getAvailableQuantity() <= 0) {
                throw new BusinessRuleException("No copies are currently available. You can reserve this book instead.");
            }
            book.setAvailableQuantity(book.getAvailableQuantity() - 1);
            bookRepository.save(book);
        }

        LocalDate dueDate = today.plusDays(appProperties.getLoanDays());
        Loan loan = new Loan(book, member, today, dueDate, LoanStatus.ACTIVE);
        return loanRepository.save(loan);
    }

    /**
     * Returns an active loan owned by {@code member}, generates a fine if overdue,
     * and either promotes the next WAITING reservation or increments {@code availableQuantity}.
     */
    @Transactional
    public Fine returnBook(Long loanId, User member) {
        Loan loan = loanRepository.findById(Objects.requireNonNull(loanId, "loanId must not be null"))
                .orElseThrow(() -> new NotFoundException("Loan not found: " + loanId));

        if (!loan.getMember().getId().equals(member.getId())) {
            throw new BusinessRuleException("You can only return your own loans.");
        }
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new BusinessRuleException("This loan has already been returned.");
        }

        LocalDate today = LocalDate.now(clock);
        loan.setReturnDate(today);
        loan.setStatus(LoanStatus.RETURNED);
        loanRepository.save(loan);

        Book lockedBook = bookRepository.findByIdForUpdate(loan.getBook().getId())
                .orElseThrow(() -> new NotFoundException("Book not found"));
        reservationService.promoteNextOrReleaseCopy(lockedBook);

        return fineService.createFineIfOverdue(loan, today);
    }

    public List<Loan> getMemberLoans(Long memberId) {
        return loanRepository.findByMemberIdOrderByIssueDateDescIdDesc(memberId);
    }

    public List<Loan> listActiveLoans(boolean overdueOnly) {
        if (overdueOnly) {
            return loanRepository.findByStatusAndDueDateBeforeOrderByDueDateAsc(
                    LoanStatus.ACTIVE, LocalDate.now(clock)
            );
        }
        return loanRepository.findByStatusOrderByDueDateAsc(LoanStatus.ACTIVE);
    }

    public boolean hasActiveLoanForBook(Long memberId, Long bookId) {
        return loanRepository.existsByMemberIdAndBookIdAndStatus(memberId, bookId, LoanStatus.ACTIVE);
    }
}
