package com.library.repository;

import com.library.domain.Loan;
import com.library.domain.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    long countByStatus(LoanStatus status);

    long countByStatusAndDueDateBefore(LoanStatus status, LocalDate date);

    long countByBookIdAndStatus(Long bookId, LoanStatus status);

    long countByMemberIdAndStatus(Long memberId, LoanStatus status);

    boolean existsByMemberIdAndBookIdAndStatus(Long memberId, Long bookId, LoanStatus status);

    boolean existsByMemberIdAndStatusAndDueDateBefore(Long memberId, LoanStatus status, LocalDate date);

    List<Loan> findByStatusOrderByDueDateAsc(LoanStatus status);

    List<Loan> findByStatusAndDueDateBeforeOrderByDueDateAsc(LoanStatus status, LocalDate date);

    List<Loan> findByMemberIdOrderByIssueDateDescIdDesc(Long memberId);
}
