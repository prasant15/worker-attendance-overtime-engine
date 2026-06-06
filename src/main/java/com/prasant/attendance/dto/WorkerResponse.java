package com.prasant.attendance.dto;

import com.prasant.attendance.enums.WorkerDesignation;

import java.math.BigDecimal;

public record WorkerResponse(
        Long id,
        String name,
        String phone,
        WorkerDesignation designation,
        BigDecimal dailyWageRate,
        boolean active
) {
}
