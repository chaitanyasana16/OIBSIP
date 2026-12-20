package com.library.service;

import com.library.config.AppProperties;
import com.library.domain.Book;
import com.library.domain.Category;
import com.library.domain.LoanStatus;
import com.library.domain.ReservationStatus;
import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.repository.BookRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.LoanRepository;
import com.library.repository.ReservationRepository;
import com.library.util.IsbnValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Business logic for catalogue browsing, searching, category management, and book CRUD.
 */
@Service
public class BookService {

    private static final List<ReservationStatus> ACTIVE_RESERVATION_STATUSES =
            List.of(ReservationStatus.WAITING, ReservationStatus.READY);

    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;
    private final AppProperties appProperties;
    private final Clock clock;

    public BookService(
            BookRepository bookRepository,
            CategoryRepository categoryRepository,
            LoanRepository loanRepository,
            ReservationRepository reservationRepository,
            AppProperties appProperties,
            Clock clock
    ) {
        this.bookRepository = bookRepository;
        this.categoryRepository = categoryRepository;
        this.loanRepository = loanRepository;
        this.reservationRepository = reservationRepository;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    public Page<Book> browse(Long categoryId, String keyword, int page) {
        int safePage = Math.max(0, page);
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        return bookRepository.searchBooks(categoryId, cleanKeyword, PageRequest.of(safePage, appProperties.getPageSize()));
    }

    public Book getById(Long id) {
        return bookRepository.findById(Objects.requireNonNull(id, "id must not be null"))
                .orElseThrow(() -> new NotFoundException("Book not found: " + id));
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Category createCategory(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            throw new BusinessRuleException("Category name is required.");
        }
        if (categoryRepository.existsByNameIgnoreCase(clean)) {
            throw new BusinessRuleException("Category '" + clean + "' already exists.");
        }
        return categoryRepository.save(new Category(clean));
    }

    @Transactional
    public Book addBook(String title, String author, String rawIsbn, Long categoryId, String newCategoryName, int totalQuantity) {
        if (totalQuantity < 0) {
            throw new BusinessRuleException("Quantity must be 0 or greater.");
        }
        String isbn = IsbnValidator.normalize(rawIsbn);
        if (!IsbnValidator.isValid(isbn)) {
            throw new BusinessRuleException("ISBN must be a valid ISBN-10 or ISBN-13 with correct check digit.");
        }
        if (bookRepository.existsByIsbn(isbn)) {
            throw new BusinessRuleException("A book with ISBN " + isbn + " already exists.");
        }

        Category category = resolveCategory(categoryId, newCategoryName);
        Book book = new Book(
                title.trim(),
                author.trim(),
                isbn,
                category,
                totalQuantity,
                totalQuantity,
                Instant.now(clock)
        );
        return bookRepository.save(book);
    }

    @Transactional
    public Book updateBook(Long id, String title, String author, String rawIsbn, Long categoryId, String newCategoryName, int newTotalQuantity) {
        Book book = bookRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Book not found: " + id));

        if (newTotalQuantity < 0) {
            throw new BusinessRuleException("Quantity must be 0 or greater.");
        }

        String isbn = IsbnValidator.normalize(rawIsbn);
        if (!IsbnValidator.isValid(isbn)) {
            throw new BusinessRuleException("ISBN must be a valid ISBN-10 or ISBN-13 with correct check digit.");
        }
        if (!isbn.equals(book.getIsbn()) && bookRepository.existsByIsbn(isbn)) {
            throw new BusinessRuleException("Another book already uses ISBN " + isbn + ".");
        }

        long activeLoans = loanRepository.countByBookIdAndStatus(book.getId(), LoanStatus.ACTIVE);
        long readyHolds = reservationRepository.countByBookIdAndStatus(book.getId(), ReservationStatus.READY);
        long committedCopies = activeLoans + readyHolds;

        if (newTotalQuantity < committedCopies) {
            throw new BusinessRuleException(
                    "Total quantity cannot be reduced below copies currently issued or held (" + committedCopies + ")."
            );
        }

        int delta = newTotalQuantity - book.getTotalQuantity();
        int newAvailable = book.getAvailableQuantity() + delta;
        if (newAvailable < 0) {
            throw new BusinessRuleException("Cannot adjust quantity below zero available copies.");
        }

        Category category = resolveCategory(categoryId, newCategoryName);
        book.setTitle(title.trim());
        book.setAuthor(author.trim());
        book.setIsbn(isbn);
        book.setCategory(category);
        book.setTotalQuantity(newTotalQuantity);
        book.setAvailableQuantity(newAvailable);

        return bookRepository.save(book);
    }

    @Transactional
    public void deleteBook(Long id) {
        Book book = getById(id);
        long activeLoans = loanRepository.countByBookIdAndStatus(id, LoanStatus.ACTIVE);
        if (activeLoans > 0) {
            throw new BusinessRuleException("Cannot delete book while it has " + activeLoans + " active loan(s).");
        }
        boolean hasReservations = reservationRepository.existsByBookIdAndStatusIn(id, ACTIVE_RESERVATION_STATUSES);
        if (hasReservations) {
            throw new BusinessRuleException("Cannot delete book while it has active reservations.");
        }
        bookRepository.delete(Objects.requireNonNull(book, "book must not be null"));
    }

    private Category resolveCategory(Long categoryId, String newCategoryName) {
        if (newCategoryName != null && !newCategoryName.trim().isEmpty()) {
            String trimmed = newCategoryName.trim();
            return categoryRepository.findByNameIgnoreCase(trimmed)
                    .orElseGet(() -> categoryRepository.save(new Category(trimmed)));
        }
        if (categoryId == null) {
            throw new BusinessRuleException("Please select an existing category or enter a new category name.");
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category not found: " + categoryId));
    }
}
