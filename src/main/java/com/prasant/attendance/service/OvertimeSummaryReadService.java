package com.prasant.attendance.service;

import com.prasant.attendance.dto.OvertimeLineResponse;
import com.prasant.attendance.dto.OvertimeSummaryResponse;
import com.prasant.attendance.entity.OvertimeEntry;
import com.prasant.attendance.entity.Worker;
import com.prasant.attendance.enums.SettlementStatus;
import com.prasant.attendance.exception.BusinessException;
import com.prasant.attendance.exception.ErrorCode;
import com.prasant.attendance.repository.OvertimeEntryRepository;
import com.prasant.attendance.repository.WorkerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class OvertimeSummaryReadService {
    private final WorkerRepository workerRepository;
    private final OvertimeEntryRepository overtimeEntryRepository;
    private final MapperService mapperService;

    public OvertimeSummaryReadService(
            WorkerRepository workerRepository,
            OvertimeEntryRepository overtimeEntryRepository,
            MapperService mapperService
    ) {
        this.workerRepository = workerRepository;
        this.overtimeEntryRepository = overtimeEntryRepository;
        this.mapperService = mapperService;
    }

    @Transactional(readOnly = true)
    public OvertimeSummaryResponse buildSummary(Long workerId, YearMonth month, BigDecimal minimumWageReference) {
        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.WORKER_NOT_FOUND, "Worker not found: " + workerId));

        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        List<OvertimeEntry> entries = overtimeEntryRepository.findWorkerMonthEntries(workerId, start, end);

        BigDecimal totalHours = entries.stream()
                .map(OvertimeEntry::getOvertimeHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAmount = entries.stream()
                .map(OvertimeEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        SettlementStatus monthStatus = entries.isEmpty()
                ? SettlementStatus.PENDING
                : entries.stream().allMatch(entry -> entry.getSettlementStatus() == SettlementStatus.SETTLED)
                ? SettlementStatus.SETTLED
                : SettlementStatus.PENDING;

        List<OvertimeLineResponse> lines = entries.stream()
                .map(mapperService::toOvertimeLineResponse)
                .toList();

        return new OvertimeSummaryResponse(
                worker.getId(),
                worker.getName(),
                month.toString(),
                totalHours,
                totalAmount,
                monthStatus,
                minimumWageReference,
                lines
        );
    }
}
