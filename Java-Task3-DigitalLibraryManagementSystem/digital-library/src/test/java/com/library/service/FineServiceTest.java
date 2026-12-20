package com.library.service;

import com.library.config.AppProperties;
import com.library.domain.Fine;
import com.library.domain.FineStatus;
import com.library.domain.Loan;
import com.library.domain.LoanStatus;
import com.library.domain.Role;
import com.library.domain.User;
import com.library.repository.FineRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class FineServiceTest {

    @Mock
    private FineRepository fineRepository;

    private FineService fineService;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.setFinePerDay(BigDecimal.valueOf(5));
        fixedClock = Clock.fixed(Instant.parse("2026-12-20T10:00:00Z"), ZoneOffset.UTC);
        fineService = new FineService(fineRepository, props, fixedClock);
    }

    @Test
    void calculatesZeroFineWhenOnTimeOrEarly() {
        LocalDate due = LocalDate.of(2026, 12, 20);
        assertEquals(new BigDecimal("0.00"), fineService.calculateFineAmount(due, due));
        assertEquals(new BigDecimal("0.00"), fineService.calculateFineAmount(due, due.minusDays(2)));
    }

    @Test
    void calculatesFineForOneDayAndTenDaysLate() {
        LocalDate due = LocalDate.of(2026, 12, 10);
        assertEquals(new BigDecimal("5.00"), fineService.calculateFineAmount(due, due.plusDays(1)));
        assertEquals(new BigDecimal("50.00"), fineService.calculateFineAmount(due, due.plusDays(10)));
    }

    @Test
    void createsSingleUnpaidFineOnlyWhenOverdue() {
        User member = new User("A", "a@test.com", "a", "hash", Role.USER, true, Instant.now(fixedClock));
        Loan loan = new Loan();
        loan.setId(1L);
        loan.setMember(member);
        loan.setDueDate(LocalDate.of(2026, 12, 15));
        loan.setStatus(LoanStatus.RETURNED);

        assertNull(fineService.createFineIfOverdue(loan, LocalDate.of(2026, 12, 15)));

        when(fineRepository.findByLoanId(1L)).thenReturn(Optional.empty());
        when(fineRepository.save(any(Fine.class))).thenAnswer(inv -> inv.getArgument(0));

        Fine created = fineService.createFineIfOverdue(loan, LocalDate.of(2026, 12, 20));
        assertEquals(new BigDecimal("25.00"), created.getAmount());
        assertEquals(FineStatus.UNPAID, created.getStatus());
    }
}
