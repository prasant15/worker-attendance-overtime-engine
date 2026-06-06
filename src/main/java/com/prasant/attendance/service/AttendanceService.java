package com.prasant.attendance.service;

import com.prasant.attendance.dto.ActiveWorkerResponse;
import com.prasant.attendance.dto.AttendanceLogResponse;
import com.prasant.attendance.dto.ClockInRequest;
import com.prasant.attendance.dto.ClockOutRequest;
import com.prasant.attendance.dto.PagedResponse;
import com.prasant.attendance.entity.AttendanceLog;
import com.prasant.attendance.entity.OvertimeEntry;
import com.prasant.attendance.entity.Site;
import com.prasant.attendance.entity.Worker;
import com.prasant.attendance.enums.SettlementStatus;
import com.prasant.attendance.exception.BusinessException;
import com.prasant.attendance.exception.ErrorCode;
import com.prasant.attendance.repository.AttendanceLogRepository;
import com.prasant.attendance.repository.OvertimeEntryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class AttendanceService {
    private static final BigDecimal REVIEW_FLAG_HOURS = BigDecimal.valueOf(16);

    private final WorkerService workerService;
    private final SiteService siteService;
    private final AttendanceLogRepository attendanceLogRepository;
    private final OvertimeEntryRepository overtimeEntryRepository;
    private final ActiveWorkerCacheService activeWorkerCacheService;
    private final OvertimeCalculator overtimeCalculator;
    private final MapperService mapperService;

    public AttendanceService(
            WorkerService workerService,
            SiteService siteService,
            AttendanceLogRepository attendanceLogRepository,
            OvertimeEntryRepository overtimeEntryRepository,
            ActiveWorkerCacheService activeWorkerCacheService,
            OvertimeCalculator overtimeCalculator,
            MapperService mapperService
    ) {
        this.workerService = workerService;
        this.siteService = siteService;
        this.attendanceLogRepository = attendanceLogRepository;
        this.overtimeEntryRepository = overtimeEntryRepository;
        this.activeWorkerCacheService = activeWorkerCacheService;
        this.overtimeCalculator = overtimeCalculator;
        this.mapperService = mapperService;
    }

    @Transactional
    public AttendanceLogResponse clockIn(ClockInRequest request) {
        Instant now = Instant.now();
        // The API uses server time for clock-in, so clients cannot submit a future timestamp.
        Worker worker = workerService.getActiveWorkerOrThrow(request.workerId());
        Site site = siteService.getActiveSiteOrThrow(request.siteId());

        attendanceLogRepository.findFirstByWorkerIdAndClockOutTimestampIsNull(worker.getId())
                .ifPresent(openLog -> {
                    throw BusinessException.conflict(
                            ErrorCode.DUPLICATE_CLOCK_IN,
                            "Worker is already clocked in at Site: " + openLog.getSite().getSiteName()
                    );
                });

        AttendanceLog log = new AttendanceLog();
        log.setWorker(worker);
        log.setSite(site);
        log.setClockInTimestamp(now);

        try {
            AttendanceLog saved = attendanceLogRepository.saveAndFlush(log);
            activeWorkerCacheService.addActiveWorker(worker, site, saved.getClockInTimestamp());
            return mapperService.toAttendanceResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw BusinessException.conflict(
                    ErrorCode.DUPLICATE_CLOCK_IN,
                    "Worker already has an open attendance entry. Please clock out first."
            );
        }
    }

    @Transactional
    public AttendanceLogResponse clockOut(ClockOutRequest request) {
        AttendanceLog openLog = attendanceLogRepository.findOpenAttendanceForUpdate(request.workerId())
                .orElseThrow(() -> BusinessException.badRequest(
                        ErrorCode.CLOCK_OUT_WITHOUT_CLOCK_IN,
                        "Worker is not currently clocked in: " + request.workerId()
                ));

        Instant clockOut = Instant.now();
        if (openLog.getClockInTimestamp().isAfter(clockOut)) {
            throw new BusinessException(ErrorCode.CLOCK_IN_TIME_INVALID, "Stored clock-in timestamp is in the future", HttpStatus.BAD_REQUEST);
        }

        BigDecimal totalHours = toHours(openLog.getClockInTimestamp(), clockOut);
        BigDecimal rawOvertime = overtimeCalculator.calculateRawOvertimeHours(totalHours);

        openLog.setClockOutTimestamp(clockOut);
        openLog.setTotalHoursWorked(totalHours);
        openLog.setOvertimeHours(rawOvertime);
        openLog.setFlagged(totalHours.compareTo(REVIEW_FLAG_HOURS) > 0);
        AttendanceLog savedLog = attendanceLogRepository.save(openLog);

        createOvertimeEntryIfNeeded(savedLog, rawOvertime);
        activeWorkerCacheService.removeActiveWorker(openLog.getWorker().getId());

        return mapperService.toAttendanceResponse(savedLog);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AttendanceLogResponse> getHistory(Long workerId, LocalDate from, LocalDate to, Pageable pageable) {
        if (to.isBefore(from)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "to date cannot be before from date");
        }
        Instant fromInstant = from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant toExclusive = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Page<AttendanceLogResponse> page = attendanceLogRepository.findWorkerHistory(workerId, fromInstant, toExclusive, pageable)
                .map(mapperService::toAttendanceResponse);
        return PagedResponse.from(page);
    }

    public List<ActiveWorkerResponse> getActiveWorkers() {
        return activeWorkerCacheService.getActiveWorkersFromRedisOnly();
    }

    private void createOvertimeEntryIfNeeded(AttendanceLog attendanceLog, BigDecimal rawOvertime) {
        if (rawOvertime.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        LocalDate overtimeDate = LocalDate.ofInstant(attendanceLog.getClockOutTimestamp(), ZoneOffset.UTC);
        YearMonth month = YearMonth.from(overtimeDate);
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        BigDecimal alreadyRecorded = overtimeEntryRepository.sumOvertimeHoursForMonth(attendanceLog.getWorker().getId(), start, end);
        BigDecimal cappedHours = overtimeCalculator.applyMonthlyCap(rawOvertime, alreadyRecorded);
        if (cappedHours.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        OvertimeCalculator.OvertimeAmount overtimeAmount = overtimeCalculator.calculateAmount(
                attendanceLog.getWorker().getDailyWageRate(),
                cappedHours
        );

        OvertimeEntry entry = new OvertimeEntry();
        entry.setWorker(attendanceLog.getWorker());
        entry.setAttendance(attendanceLog);
        entry.setDate(overtimeDate);
        entry.setOvertimeHours(cappedHours);
        entry.setOvertimeRateApplied(overtimeAmount.effectiveHourlyRate());
        entry.setAmount(overtimeAmount.amount());
        entry.setSettlementStatus(SettlementStatus.PENDING);
        overtimeEntryRepository.save(entry);
    }

    private BigDecimal toHours(Instant start, Instant end) {
        long seconds = Duration.between(start, end).getSeconds();
        return BigDecimal.valueOf(seconds).divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
    }
}
