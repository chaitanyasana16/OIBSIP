package com.library.service;

import com.library.config.AppProperties;
import com.library.domain.Fine;
import com.library.domain.FineStatus;
import com.library.domain.Loan;
import com.library.domain.User;
import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.repository.FineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

/**
 * Business logic for fine calculation, retrieval, and admin payment processing.
 */
@Service
public class FineService {

    private final FineRepository fineRepository;
    private final AppProperties appProperties;
    private final Clock clock;

    public FineService(FineRepository fineRepository, AppProperties appProperties, Clock clock) {
        this.fineRepository = fineRepository;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    /**
     * Calculates overdue days between {@code dueDate} and {@code asOfDate}, minimum 0.
     */
    public long calculateOverdueDays(LocalDate dueDate, LocalDate asOfDate) {
        long days = ChronoUnit.DAYS.between(dueDate, asOfDate);
        return Math.max(0L, days);
    }

    /**
     * Calculates fine amount in ₹ with scale 2: {@code daysOverdue * finePerDay}.
     */
    public BigDecimal calculateFineAmount(LocalDate dueDate, LocalDate asOfDate) {
        long overdueDays = calculateOverdueDays(dueDate, asOfDate);
        BigDecimal rate = appProperties.getFinePerDay();
        return rate.multiply(BigDecimal.valueOf(overdueDays)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Creates a single UNPAID fine for an overdue returned loan.
     */
    @Transactional
    public Fine createFineIfOverdue(Loan loan, LocalDate returnDate) {
        BigDecimal amount = calculateFineAmount(loan.getDueDate(), returnDate);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return fineRepository.findByLoanId(loan.getId())
                .orElseGet(() -> fineRepository.save(new Fine(
                        loan, loan.getMember(), amount, FineStatus.UNPAID, Instant.now(clock)
                )));
    }

    public List<Fine> listFines(String statusFilter) {
        if ("UNPAID".equalsIgnoreCase(statusFilter)) {
            return fineRepository.findByStatusOrderByCreatedAtDesc(FineStatus.UNPAID);
        }
        if ("PAID".equalsIgnoreCase(statusFilter)) {
            return fineRepository.findByStatusOrderByCreatedAtDesc(FineStatus.PAID);
        }
        return fineRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Fine> getMemberFines(Long memberId) {
        return fineRepository.findByMemberIdOrderByCreatedAtDesc(memberId);
    }

    public BigDecimal getUnpaidTotalForMember(Long memberId) {
        BigDecimal sum = fineRepository.sumAmountByMemberIdAndStatus(memberId, FineStatus.UNPAID);
        return sum == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : sum.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public Fine markAsPaid(Long fineId, User admin) {
        Fine fine = fineRepository.findById(Objects.requireNonNull(fineId, "fineId must not be null"))
                .orElseThrow(() -> new NotFoundException("Fine not found: " + fineId));
        if (fine.getStatus() == FineStatus.PAID) {
            throw new BusinessRuleException("This fine is already marked as paid.");
        }
        fine.setStatus(FineStatus.PAID);
        fine.setPaidAt(Instant.now(clock));
        fine.setProcessedBy(admin);
        return fineRepository.save(fine);
    }
}
