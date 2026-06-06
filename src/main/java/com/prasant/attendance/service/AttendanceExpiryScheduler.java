package com.prasant.attendance.service;

import com.prasant.attendance.entity.AttendanceLog;
import com.prasant.attendance.repository.AttendanceLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class AttendanceExpiryScheduler {
    private static final Logger log = LoggerFactory.getLogger(AttendanceExpiryScheduler.class);
    private static final Duration MAX_ACTIVE_SHIFT = Duration.ofHours(16);

    private final AttendanceLogRepository attendanceLogRepository;
    private final ActiveWorkerCacheService activeWorkerCacheService;

    public AttendanceExpiryScheduler(
            AttendanceLogRepository attendanceLogRepository,
            ActiveWorkerCacheService activeWorkerCacheService
    ) {
        this.attendanceLogRepository = attendanceLogRepository;
        this.activeWorkerCacheService = activeWorkerCacheService;
    }

    @Scheduled(fixedDelayString = "${app.attendance.expiry-scan-delay-ms:1800000}")
    @Transactional
    public void flagExpiredOpenAttendance() {
        Instant threshold = Instant.now().minus(MAX_ACTIVE_SHIFT);
        List<AttendanceLog> expired = attendanceLogRepository.findExpiredOpenAttendances(threshold);
        for (AttendanceLog logEntry : expired) {
            logEntry.setFlagged(true);
            activeWorkerCacheService.removeActiveWorker(logEntry.getWorker().getId());
        }
        if (!expired.isEmpty()) {
            attendanceLogRepository.saveAll(expired);
            log.warn("Flagged {} open attendance records older than 16 hours", expired.size());
        }
    }
}
