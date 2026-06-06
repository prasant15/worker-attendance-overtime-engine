package com.prasant.attendance.dto;

import com.prasant.attendance.enums.SettlementStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OvertimeLineResponse(
        Long overtimeEntryId,
        Long attendanceId,
        LocalDate date,
        BigDecimal overtimeHours,
        BigDecimal overtimeRateApplied,
        BigDecimal amount,
        SettlementStatus settlementStatus
) {
}
