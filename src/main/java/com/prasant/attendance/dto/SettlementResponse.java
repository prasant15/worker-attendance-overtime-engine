package com.prasant.attendance.dto;

import java.math.BigDecimal;

public record SettlementResponse(
        Long workerId,
        String month,
        int settledEntries,
        BigDecimal totalAmount
) {
}
