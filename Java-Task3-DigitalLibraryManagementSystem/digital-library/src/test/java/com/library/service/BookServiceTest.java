package com.library.service;

import com.library.config.AppProperties;
import com.library.domain.Book;
import com.library.domain.Category;
import com.library.domain.LoanStatus;
import com.library.exception.BusinessRuleException;
import com.library.repository.BookRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.LoanRepository;
import com.library.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class BookServiceTest {

    @Mock private BookRepository bookRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private ReservationRepository reservationRepository;

    private BookService bookService;
    private Category cs;
    private Book book;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-20T00:00:00Z"), ZoneOffset.UTC);
        bookService = new BookService(bookRepository, categoryRepository, loanRepository, reservationRepository, new AppProperties(), clock);
        cs = new Category("Computer Science");
        cs.setId(1L);
        book = new Book("Effective Java", "Joshua Bloch", "9780134685991", cs, 5, 3, Instant.now(clock));
        book.setId(1L);
    }

    @Test
    void editQuantityAdjustsAvailableByDeltaAndRejectsBelowIssued() {
        when(bookRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(book));
        when(loanRepository.countByBookIdAndStatus(1L, LoanStatus.ACTIVE)).thenReturn(2L);
        when(reservationRepository.countByBookIdAndStatus(any(), any())).thenReturn(0L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cs));
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(BusinessRuleException.class, () ->
                bookService.updateBook(1L, "Effective Java", "Joshua Bloch", "9780134685991", 1L, null, 1));

        Book updated = bookService.updateBook(1L, "Effective Java", "Joshua Bloch", "9780134685991", 1L, null, 7);
        assertEquals(7, updated.getTotalQuantity());
        assertEquals(5, updated.getAvailableQuantity());
    }

    @Test
    void deleteBlockedWhenActiveLoansExist() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(loanRepository.countByBookIdAndStatus(1L, LoanStatus.ACTIVE)).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> bookService.deleteBook(1L));
    }
}
