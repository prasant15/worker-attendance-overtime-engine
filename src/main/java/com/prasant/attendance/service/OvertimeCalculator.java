package com.prasant.attendance.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class OvertimeCalculator {
    public static final BigDecimal STANDARD_SHIFT_HOURS = BigDecimal.valueOf(8);
    public static final BigDecimal MONTHLY_CAP_HOURS = BigDecimal.valueOf(60);
    private static final BigDecimal FIRST_TIER_HOURS = BigDecimal.valueOf(2);
    private static final BigDecimal FIRST_TIER_MULTIPLIER = BigDecimal.valueOf(1.5);
    private static final BigDecimal SECOND_TIER_MULTIPLIER = BigDecimal.valueOf(2);

    public BigDecimal calculateRawOvertimeHours(BigDecimal totalHoursWorked) {
        return totalHoursWorked.subtract(STANDARD_SHIFT_HOURS).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal applyMonthlyCap(BigDecimal rawOvertimeHours, BigDecimal alreadyRecordedHours) {
        BigDecimal remaining = MONTHLY_CAP_HOURS.subtract(alreadyRecordedHours).max(BigDecimal.ZERO);
        return rawOvertimeHours.min(remaining).setScale(2, RoundingMode.HALF_UP);
    }

    public OvertimeAmount calculateAmount(BigDecimal dailyWageRate, BigDecimal overtimeHours) {
        if (overtimeHours.compareTo(BigDecimal.ZERO) <= 0) {
            return new OvertimeAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }

        BigDecimal baseHourlyRate = dailyWageRate.divide(STANDARD_SHIFT_HOURS, 4, RoundingMode.HALF_UP);
        BigDecimal firstTierHours = overtimeHours.min(FIRST_TIER_HOURS);
        BigDecimal secondTierHours = overtimeHours.subtract(firstTierHours).max(BigDecimal.ZERO);

        BigDecimal firstTierAmount = firstTierHours.multiply(baseHourlyRate).multiply(FIRST_TIER_MULTIPLIER);
        BigDecimal secondTierAmount = secondTierHours.multiply(baseHourlyRate).multiply(SECOND_TIER_MULTIPLIER);
        BigDecimal totalAmount = firstTierAmount.add(secondTierAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal effectiveRate = totalAmount.divide(overtimeHours, 2, RoundingMode.HALF_UP);

        return new OvertimeAmount(effectiveRate, totalAmount);
    }

    public record OvertimeAmount(BigDecimal effectiveHourlyRate, BigDecimal amount) {
    }
}
