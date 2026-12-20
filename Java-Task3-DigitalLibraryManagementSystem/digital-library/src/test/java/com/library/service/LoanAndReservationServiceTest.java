package com.library.service;

import com.library.config.AppProperties;
import com.library.domain.Book;
import com.library.domain.Category;
import com.library.domain.Loan;
import com.library.domain.LoanStatus;
import com.library.domain.Reservation;
import com.library.domain.ReservationStatus;
import com.library.domain.Role;
import com.library.domain.User;
import com.library.exception.BusinessRuleException;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class LoanAndReservationServiceTest {

    @Mock private LoanRepository loanRepository;
    @Mock private BookRepository bookRepository;
    @Mock private ReservationRepository reservationRepository;
    @Mock private FineService fineService;

    private Clock clock;
    private AppProperties props;
    private ReservationService reservationService;
    private LoanService loanService;
    private User member;
    private User otherMember;
    private Book book;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC);
        props = new AppProperties();
        props.setLoanDays(14);
        props.setMaxActiveLoans(3);
        props.setMaxUnpaidFine(BigDecimal.valueOf(100));
        props.setHoldHours(48);

        reservationService = new ReservationService(reservationRepository, bookRepository, loanRepository, props, clock);
        loanService = new LoanService(loanRepository, bookRepository, reservationRepository, reservationService, fineService, props, clock);

        member = new User("Member 1", "m1@test.com", "m1", "h", Role.USER, true, Instant.now(clock));
        member.setId(1L);
        otherMember = new User("Member 2", "m2@test.com", "m2", "h", Role.USER, true, Instant.now(clock));
        otherMember.setId(2L);

        book = new Book("Clean Code", "Robert Martin", "9780132350884", new Category("CS"), 2, 2, Instant.now(clock));
        book.setId(10L);
    }

    @Test
    void issueDecrementsAvailability() {
        when(loanRepository.countByMemberIdAndStatus(1L, LoanStatus.ACTIVE)).thenReturn(0L);
        when(loanRepository.existsByMemberIdAndBookIdAndStatus(1L, 10L, LoanStatus.ACTIVE)).thenReturn(false);
        when(loanRepository.existsByMemberIdAndStatusAndDueDateBefore(1L, LoanStatus.ACTIVE, LocalDate.now(clock))).thenReturn(false);
        when(fineService.getUnpaidTotalForMember(1L)).thenReturn(BigDecimal.ZERO);
        when(bookRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        when(reservationRepository.findFirstByBookIdAndMemberIdAndStatus(10L, 1L, ReservationStatus.READY)).thenReturn(Optional.empty());
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        Loan loan = loanService.issueBook(10L, member);
        assertEquals(1, book.getAvailableQuantity());
        assertEquals(LocalDate.of(2026, 12, 20), loan.getIssueDate());
        assertEquals(LocalDate.of(2027, 1, 3), loan.getDueDate());
    }

    @Test
    void issueBlockedAtZeroCopiesMaxLoansOverdueHighFineAndDuplicate() {
        // Max loans
        when(loanRepository.countByMemberIdAndStatus(1L, LoanStatus.ACTIVE)).thenReturn(3L);
        assertThrows(BusinessRuleException.class, () -> loanService.issueBook(10L, member));

        // Duplicate book
        when(loanRepository.countByMemberIdAndStatus(1L, LoanStatus.ACTIVE)).thenReturn(1L);
        when(loanRepository.existsByMemberIdAndBookIdAndStatus(1L, 10L, LoanStatus.ACTIVE)).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> loanService.issueBook(10L, member));

        // Overdue loan
        when(loanRepository.existsByMemberIdAndBookIdAndStatus(1L, 10L, LoanStatus.ACTIVE)).thenReturn(false);
        when(loanRepository.existsByMemberIdAndStatusAndDueDateBefore(1L, LoanStatus.ACTIVE, LocalDate.now(clock))).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> loanService.issueBook(10L, member));

        // High unpaid fine
        when(loanRepository.existsByMemberIdAndStatusAndDueDateBefore(1L, LoanStatus.ACTIVE, LocalDate.now(clock))).thenReturn(false);
        when(fineService.getUnpaidTotalForMember(1L)).thenReturn(new BigDecimal("105.00"));
        assertThrows(BusinessRuleException.class, () -> loanService.issueBook(10L, member));

        // Zero copies available
        when(fineService.getUnpaidTotalForMember(1L)).thenReturn(BigDecimal.ZERO);
        book.setAvailableQuantity(0);
        when(bookRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        when(reservationRepository.findFirstByBookIdAndMemberIdAndStatus(10L, 1L, ReservationStatus.READY)).thenReturn(Optional.empty());
        assertThrows(BusinessRuleException.class, () -> loanService.issueBook(10L, member));
    }

    @Test
    void returnIncrementsAvailabilityWhenNoQueueAndCannotReturnOthersLoan() {
        Loan loan = new Loan(book, member, LocalDate.now(clock), LocalDate.now(clock).plusDays(14), LoanStatus.ACTIVE);
        loan.setId(5L);
        book.setAvailableQuantity(1);

        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));
        assertThrows(BusinessRuleException.class, () -> loanService.returnBook(5L, otherMember));

        when(bookRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        when(reservationRepository.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.empty());

        loanService.returnBook(5L, member);
        assertEquals(LoanStatus.RETURNED, loan.getStatus());
        assertEquals(2, book.getAvailableQuantity());
    }

    @Test
    void reservationOnlyAtZeroCopiesAndFifoPromotesOnReturn() {
        when(bookRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        assertThrows(BusinessRuleException.class, () -> reservationService.reserveBook(10L, member));

        book.setAvailableQuantity(0);
        when(loanRepository.existsByMemberIdAndBookIdAndStatus(2L, 10L, LoanStatus.ACTIVE)).thenReturn(false);
        when(reservationRepository.existsByMemberIdAndBookIdAndStatusIn(2L, 10L, List.of(ReservationStatus.WAITING, ReservationStatus.READY)))
                .thenReturn(false);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation res = reservationService.reserveBook(10L, otherMember);
        assertEquals(ReservationStatus.WAITING, res.getStatus());

        when(reservationRepository.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(res));
        Optional<Reservation> promoted = reservationService.promoteNextOrReleaseCopy(book);
        assertEquals(ReservationStatus.READY, promoted.orElseThrow().getStatus());
        assertNotNull(res.getHoldExpiresAt());
        assertEquals(0, book.getAvailableQuantity());
    }

    @Test
    void holdExpiryPromotesNextInQueue() {
        book.setAvailableQuantity(0);
        Reservation expired = new Reservation(book, member, Instant.now(clock).minusSeconds(180000), ReservationStatus.READY);
        expired.setHoldExpiresAt(Instant.now(clock).minusSeconds(10));
        Reservation next = new Reservation(book, otherMember, Instant.now(clock).minusSeconds(90000), ReservationStatus.WAITING);

        when(reservationRepository.findByStatusAndHoldExpiresAtBefore(ReservationStatus.READY, Instant.now(clock)))
                .thenReturn(List.of(expired));
        when(bookRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        when(reservationRepository.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(next));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        int count = reservationService.expireOverdueHolds();
        assertEquals(1, count);
        assertEquals(ReservationStatus.EXPIRED, expired.getStatus());
        assertEquals(ReservationStatus.READY, next.getStatus());
    }
}
