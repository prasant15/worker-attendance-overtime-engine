package com.prasant.attendance.dto;

import jakarta.validation.constraints.NotNull;

public record ClockInRequest(
        @NotNull Long workerId,
        @NotNull Long siteId
) {
}
