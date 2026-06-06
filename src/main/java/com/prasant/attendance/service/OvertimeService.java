package com.prasant.attendance.service;

import com.prasant.attendance.dto.OvertimeSummaryResponse;
import com.prasant.attendance.dto.SettlementResponse;
import com.prasant.attendance.entity.OvertimeEntry;
import com.prasant.attendance.enums.SettlementStatus;
import com.prasant.attendance.event.OvertimeSettledEvent;
import com.prasant.attendance.exception.BusinessException;
import com.prasant.attendance.exception.ErrorCode;
import com.prasant.attendance.repository.OvertimeEntryRepository;
import com.prasant.attendance.repository.WorkerRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class OvertimeService {
    private final OvertimeEntryRepository overtimeEntryRepository;
    private final WorkerRepository workerRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final MinimumWageClient minimumWageClient;
    private final OvertimeSummaryReadService overtimeSummaryReadService;

    public OvertimeService(
            OvertimeEntryRepository overtimeEntryRepository,
            WorkerRepository workerRepository,
            ApplicationEventPublisher eventPublisher,
            MinimumWageClient minimumWageClient,
            OvertimeSummaryReadService overtimeSummaryReadService
    ) {
        this.overtimeEntryRepository = overtimeEntryRepository;
        this.workerRepository = workerRepository;
        this.eventPublisher = eventPublisher;
        this.minimumWageClient = minimumWageClient;
        this.overtimeSummaryReadService = overtimeSummaryReadService;
    }

    public OvertimeSummaryResponse getMonthlySummary(Long workerId, YearMonth month) {
        // LF-205 fix: external network I/O happens before any @Transactional DB method opens a connection.
        BigDecimal minimumWageReference = minimumWageClient.fetchLatestRateSafely();
        return overtimeSummaryReadService.buildSummary(workerId, month, minimumWageReference);
    }

    @Transactional
    public SettlementResponse settle(Long workerId, YearMonth month) {
        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
        if (!month.isBefore(currentMonth)) {
            throw BusinessException.badRequest(
                    ErrorCode.CURRENT_MONTH_SETTLEMENT_NOT_ALLOWED,
                    "Cannot settle current or future month. Only completed months are allowed."
            );
        }

        var worker = workerRepository.findById(workerId)
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.WORKER_NOT_FOUND, "Worker not found: " + workerId));

        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        List<OvertimeEntry> entries = overtimeEntryRepository.findWorkerMonthEntriesForUpdate(workerId, start, end);

        if (entries.isEmpty()) {
            return new SettlementResponse(workerId, month.toString(), 0, BigDecimal.ZERO);
        }

        boolean allSettled = entries.stream().allMatch(entry -> entry.getSettlementStatus() == SettlementStatus.SETTLED);
        if (allSettled) {
            throw BusinessException.conflict(ErrorCode.ALREADY_SETTLED, "Overtime already settled for " + month);
        }

        BigDecimal totalAmount = entries.stream()
                .filter(entry -> entry.getSettlementStatus() == SettlementStatus.PENDING)
                .map(OvertimeEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int settledCount = 0;
        for (OvertimeEntry entry : entries) {
            if (entry.getSettlementStatus() == SettlementStatus.PENDING) {
                entry.setSettlementStatus(SettlementStatus.SETTLED);
                settledCount++;
            }
        }
        overtimeEntryRepository.saveAll(entries);

        // LF-204 fix: event listener sends SMS only AFTER transaction commit.
        eventPublisher.publishEvent(new OvertimeSettledEvent(worker.getId(), worker.getName(), worker.getPhone(), month.toString(), totalAmount));

        return new SettlementResponse(workerId, month.toString(), settledCount, totalAmount);
    }
}
