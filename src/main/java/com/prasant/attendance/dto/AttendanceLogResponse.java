package com.prasant.attendance.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AttendanceLogResponse(
        Long attendanceId,
        Long workerId,
        String workerName,
        Long siteId,
        String siteName,
        Instant clockInTimestamp,
        Instant clockOutTimestamp,
        BigDecimal totalHoursWorked,
        BigDecimal overtimeHours,
        boolean flagged
) {
}
