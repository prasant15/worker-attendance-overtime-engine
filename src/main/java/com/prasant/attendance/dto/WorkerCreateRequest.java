package com.prasant.attendance.dto;

import com.prasant.attendance.enums.WorkerDesignation;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record WorkerCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 20) String phone,
        @NotNull WorkerDesignation designation,
        @NotNull @DecimalMin("0.00") BigDecimal dailyWageRate,
        Boolean active
) {
}
