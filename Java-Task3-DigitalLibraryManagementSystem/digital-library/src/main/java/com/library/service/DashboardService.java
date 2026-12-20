package com.library.service;

import com.library.domain.FineStatus;
import com.library.domain.LoanStatus;
import com.library.domain.QueryStatus;
import com.library.domain.Role;
import com.library.repository.BookRepository;
import com.library.repository.FineRepository;
import com.library.repository.LibraryQueryRepository;
import com.library.repository.LoanRepository;
import com.library.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Aggregates KPI metrics for the admin dashboard.
 */
@Service
public class DashboardService {

    public record DashboardStats(
            long totalTitles,
            long copiesIssued,
            long overdueLoans,
            long members,
            BigDecimal unpaidFinesTotal,
            long openQueries
    ) {
    }

    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final UserRepository userRepository;
    private final FineRepository fineRepository;
    private final LibraryQueryRepository queryRepository;
    private final Clock clock;

    public DashboardService(
            BookRepository bookRepository,
            LoanRepository loanRepository,
            UserRepository userRepository,
            FineRepository fineRepository,
            LibraryQueryRepository queryRepository,
            Clock clock
    ) {
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.userRepository = userRepository;
        this.fineRepository = fineRepository;
        this.queryRepository = queryRepository;
        this.clock = clock;
    }

    public DashboardStats getStats() {
        LocalDate today = LocalDate.now(clock);
        BigDecimal unpaid = fineRepository.sumAmountByStatus(FineStatus.UNPAID);
        BigDecimal formattedUnpaid = (unpaid == null ? BigDecimal.ZERO : unpaid).setScale(2, RoundingMode.HALF_UP);

        return new DashboardStats(
                bookRepository.count(),
                loanRepository.countByStatus(LoanStatus.ACTIVE),
                loanRepository.countByStatusAndDueDateBefore(LoanStatus.ACTIVE, today),
                userRepository.countByRole(Role.USER),
                formattedUnpaid,
                queryRepository.countByStatus(QueryStatus.OPEN)
        );
    }
}
