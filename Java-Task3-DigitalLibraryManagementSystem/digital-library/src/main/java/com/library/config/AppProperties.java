package com.library.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * Strongly-typed configuration properties for configurable library business rules.
 */
@ConfigurationProperties(prefix = "library")
public class AppProperties {

    private int loanDays = 14;
    private int maxActiveLoans = 3;
    private BigDecimal finePerDay = BigDecimal.valueOf(5);
    private BigDecimal maxUnpaidFine = BigDecimal.valueOf(100);
    private int holdHours = 48;
    private int pageSize = 10;

    public int getLoanDays() { return loanDays; }
    public void setLoanDays(int loanDays) { this.loanDays = loanDays; }

    public int getMaxActiveLoans() { return maxActiveLoans; }
    public void setMaxActiveLoans(int maxActiveLoans) { this.maxActiveLoans = maxActiveLoans; }

    public BigDecimal getFinePerDay() { return finePerDay; }
    public void setFinePerDay(BigDecimal finePerDay) { this.finePerDay = finePerDay; }

    public BigDecimal getMaxUnpaidFine() { return maxUnpaidFine; }
    public void setMaxUnpaidFine(BigDecimal maxUnpaidFine) { this.maxUnpaidFine = maxUnpaidFine; }

    public int getHoldHours() { return holdHours; }
    public void setHoldHours(int holdHours) { this.holdHours = holdHours; }

    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
}
