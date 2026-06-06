package com.prasant.attendance.dto;

import jakarta.validation.constraints.NotNull;

public record ClockOutRequest(@NotNull Long workerId) {
}
