package com.prasant.attendance.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OvertimeCalculatorTest {

    private final OvertimeCalculator calculator = new OvertimeCalculator();

    @Test
    void calculatesTieredOvertimeAmount() {
        OvertimeCalculator.OvertimeAmount result = calculator.calculateAmount(BigDecimal.valueOf(800), BigDecimal.valueOf(3));

        assertThat(result.amount()).isEqualByComparingTo("500.00");
        assertThat(result.effectiveHourlyRate()).isEqualByComparingTo("166.67");
    }

    @Test
    void capsMonthlyOvertimeAtSixtyHours() {
        BigDecimal capped = calculator.applyMonthlyCap(BigDecimal.valueOf(5), BigDecimal.valueOf(58));

        assertThat(capped).isEqualByComparingTo("2.00");
    }
}
