package com.library.config;

import com.library.domain.Book;
import com.library.domain.Category;
import com.library.domain.LibraryQuery;
import com.library.domain.Loan;
import com.library.domain.LoanStatus;
import com.library.domain.QueryStatus;
import com.library.domain.Role;
import com.library.domain.User;
import com.library.repository.BookRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.LibraryQueryRepository;
import com.library.repository.LoanRepository;
import com.library.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Seeds initial Engineering Digital Library data idempotently when the database is empty.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final LibraryQueryRepository queryRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DataSeeder(
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            BookRepository bookRepository,
            LoanRepository loanRepository,
            LibraryQueryRepository queryRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.queryRepository = queryRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0 || bookRepository.count() > 0) {
            return;
        }

        Instant now = Instant.now(clock);
        LocalDate today = LocalDate.now(clock);

        User admin = userRepository.save(new User(
                "Chief Librarian", "admin@englibrary.edu", "admin",
                passwordEncoder.encode("Admin@123"), Role.ADMIN, true, now
        ));
        User member1 = userRepository.save(new User(
                "Aarav Sharma (CSE)", "member1@englibrary.edu", "member1",
                passwordEncoder.encode("Member@123"), Role.USER, true, now
        ));
        User member2 = userRepository.save(new User(
                "Priya Nair (ECE)", "member2@englibrary.edu", "member2",
                passwordEncoder.encode("Member@123"), Role.USER, true, now
        ));

        Map<String, Category> cats = new LinkedHashMap<>();
        for (String name : List.of(
                "Computer Science & IT",
                "Electronics (ECE)",
                "Mechanical Engineering",
                "Civil Engineering",
                "Electrical (EEE)",
                "Maths & Physics"
        )) {
            cats.put(name, categoryRepository.save(new Category(name)));
        }

        String[][] catalog = {
                // Computer Science & IT
                {"Introduction to Algorithms", "Thomas H. Cormen", "Computer Science & IT", "4"},
                {"Operating System Concepts", "Abraham Silberschatz", "Computer Science & IT", "1"},
                {"Database System Concepts", "Henry F. Korth", "Computer Science & IT", "3"},
                {"Computer Networks", "Andrew S. Tanenbaum", "Computer Science & IT", "3"},
                {"Clean Code", "Robert C. Martin", "Computer Science & IT", "4"},
                {"Effective Java", "Joshua Bloch", "Computer Science & IT", "3"},

                // Electronics (ECE)
                {"Signals and Systems", "Alan V. Oppenheim", "Electronics (ECE)", "3"},
                {"Digital Logic and Computer Design", "M. Morris Mano", "Electronics (ECE)", "4"},
                {"Microelectronic Circuits", "Adel S. Sedra", "Electronics (ECE)", "2"},
                {"Electronic Devices and Circuit Theory", "Robert L. Boylestad", "Electronics (ECE)", "3"},

                // Mechanical Engineering
                {"Engineering Thermodynamics", "P. K. Nag", "Mechanical Engineering", "4"},
                {"Fluid Mechanics", "Frank M. White", "Mechanical Engineering", "3"},
                {"Strength of Materials", "R. K. Bansal", "Mechanical Engineering", "3"},
                {"Theory of Machines", "S. S. Rattan", "Mechanical Engineering", "2"},

                // Civil Engineering
                {"Structural Analysis", "R. C. Hibbeler", "Civil Engineering", "3"},
                {"Surveying Vol. 1", "B. C. Punmia", "Civil Engineering", "3"},
                {"Soil Mechanics and Foundations", "K. R. Arora", "Civil Engineering", "2"},
                {"Concrete Technology", "M. S. Shetty", "Civil Engineering", "3"},

                // Electrical (EEE)
                {"Fundamentals of Electric Circuits", "Charles K. Alexander", "Electrical (EEE)", "4"},
                {"Modern Control Engineering", "Katsuhiko Ogata", "Electrical (EEE)", "2"},
                {"Electric Machinery", "A. E. Fitzgerald", "Electrical (EEE)", "2"},
                {"Power System Analysis", "John J. Grainger", "Electrical (EEE)", "3"},

                // Maths & Physics
                {"Higher Engineering Mathematics", "B. S. Grewal", "Maths & Physics", "5"},
                {"Discrete Mathematics and Its Applications", "Kenneth H. Rosen", "Maths & Physics", "4"},
                {"Linear Algebra and Its Applications", "Gilbert Strang", "Maths & Physics", "3"},
                {"Concepts of Modern Physics", "Arthur Beiser", "Maths & Physics", "3"}
        };

        Book onTimeBook = null;
        Book zeroCopyBook = null;
        Book overdueBook = null;

        for (int i = 0; i < catalog.length; i++) {
            String[] row = catalog[i];
            int qty = Integer.parseInt(row[3]);
            String isbn = buildValidIsbn13(978000000200L + i);
            Book book = bookRepository.save(new Book(
                    row[0], row[1], isbn, cats.get(row[2]), qty, qty, now
            ));
            if (i == 0) {
                onTimeBook = book;
            }
            if (i == 1) {
                zeroCopyBook = book;
            }
            if (i == 5) {
                overdueBook = book;
            }
        }

        // Sample active on-time loan for member1 (CSE student)
        if (onTimeBook != null) {
            onTimeBook.setAvailableQuantity(onTimeBook.getAvailableQuantity() - 1);
            bookRepository.save(onTimeBook);
            loanRepository.save(new Loan(
                    onTimeBook, member1, today.minusDays(4), today.plusDays(10), LoanStatus.ACTIVE
            ));
        }

        // Single copy of Operating System Concepts issued to member1 so others can test reservations!
        if (zeroCopyBook != null) {
            zeroCopyBook.setAvailableQuantity(0);
            bookRepository.save(zeroCopyBook);
            loanRepository.save(new Loan(
                    zeroCopyBook, member1, today.minusDays(2), today.plusDays(12), LoanStatus.ACTIVE
            ));
        }

        // Sample overdue loan for member2 (ECE student — 6 days overdue -> ₹30.00 fine on return)
        if (overdueBook != null) {
            overdueBook.setAvailableQuantity(overdueBook.getAvailableQuantity() - 1);
            bookRepository.save(overdueBook);
            loanRepository.save(new Loan(
                    overdueBook, member2, today.minusDays(20), today.minusDays(6), LoanStatus.ACTIVE
            ));
        }

        // Sample open query from engineering student
        queryRepository.save(new LibraryQuery(
                member1,
                "Need more copies of Operating System Concepts",
                "Mid-semester exams are starting soon. Could the library add 2 more copies of Silberschatz OS?",
                QueryStatus.OPEN,
                now
        ));

        LOGGER.info("Seeded Engineering Digital Library: admin={}, members=2, departments={}, books={}",
                admin.getUsername(), cats.size(), catalog.length);
    }

    private String buildValidIsbn13(long first12) {
        String prefix = String.format("%012d", first12);
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = prefix.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int check = (10 - (sum % 10)) % 10;
        return prefix + check;
    }
}
