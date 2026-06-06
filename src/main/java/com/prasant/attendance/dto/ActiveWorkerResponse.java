package com.prasant.attendance.dto;

import java.time.Instant;

public record ActiveWorkerResponse(
        Long workerId,
        String workerName,
        String designation,
        String phone,
        Long siteId,
        String siteName,
        String siteLocation,
        Instant clockInTimestamp
) {
}
