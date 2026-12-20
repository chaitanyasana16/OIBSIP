package com.library.repository;

import com.library.domain.Fine;
import com.library.domain.FineStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface FineRepository extends JpaRepository<Fine, Long> {

    Optional<Fine> findByLoanId(Long loanId);

    boolean existsByMemberIdAndStatus(Long memberId, FineStatus status);

    List<Fine> findAllByOrderByCreatedAtDesc();

    List<Fine> findByStatusOrderByCreatedAtDesc(FineStatus status);

    List<Fine> findByMemberIdOrderByCreatedAtDesc(Long memberId);

    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM Fine f WHERE f.status = :status")
    BigDecimal sumAmountByStatus(@Param("status") FineStatus status);

    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM Fine f WHERE f.member.id = :memberId AND f.status = :status")
    BigDecimal sumAmountByMemberIdAndStatus(@Param("memberId") Long memberId, @Param("status") FineStatus status);
}
