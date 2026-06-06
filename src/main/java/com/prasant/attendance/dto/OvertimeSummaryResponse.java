package com.prasant.attendance.dto;

import com.prasant.attendance.enums.SettlementStatus;

import java.math.BigDecimal;
import java.util.List;

public record OvertimeSummaryResponse(
        Long workerId,
        String workerName,
        String month,
        BigDecimal totalOvertimeHours,
        BigDecimal totalPayoutAmount,
        SettlementStatus settlementStatus,
        BigDecimal minimumWageReference,
        List<OvertimeLineResponse> breakdownByDate
) {
}
