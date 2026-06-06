package com.prasant.attendance.event;

import java.math.BigDecimal;

public record OvertimeSettledEvent(
        Long workerId,
        String workerName,
        String phone,
        String month,
        BigDecimal totalAmount
) {
}
