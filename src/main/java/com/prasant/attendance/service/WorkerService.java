package com.prasant.attendance.service;

import com.prasant.attendance.dto.WorkerCreateRequest;
import com.prasant.attendance.dto.WorkerResponse;
import com.prasant.attendance.entity.AttendanceLog;
import com.prasant.attendance.entity.Worker;
import com.prasant.attendance.exception.BusinessException;
import com.prasant.attendance.exception.ErrorCode;
import com.prasant.attendance.repository.AttendanceLogRepository;
import com.prasant.attendance.repository.WorkerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkerService {
    private final WorkerRepository workerRepository;
    private final AttendanceLogRepository attendanceLogRepository;
    private final ActiveWorkerCacheService activeWorkerCacheService;
    private final MapperService mapperService;

    public WorkerService(
            WorkerRepository workerRepository,
            AttendanceLogRepository attendanceLogRepository,
            ActiveWorkerCacheService activeWorkerCacheService,
            MapperService mapperService
    ) {
        this.workerRepository = workerRepository;
        this.attendanceLogRepository = attendanceLogRepository;
        this.activeWorkerCacheService = activeWorkerCacheService;
        this.mapperService = mapperService;
    }

    @Transactional
    public WorkerResponse create(WorkerCreateRequest request) {
        Worker worker = new Worker();
        apply(worker, request);
        Worker saved = workerRepository.save(worker);
        return mapperService.toWorkerResponse(saved);
    }

    @Transactional
    public WorkerResponse update(Long workerId, WorkerCreateRequest request) {
        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.WORKER_NOT_FOUND, "Worker not found: " + workerId));

        apply(worker, request);
        Worker saved = workerRepository.save(worker);

        // Cache invalidation + refresh: active list should never contain stale name/designation/wage profile data.
        activeWorkerCacheService.invalidateWorker(workerId);
        attendanceLogRepository.findFirstByWorkerIdAndClockOutTimestampIsNull(workerId)
                .ifPresent(openLog -> activeWorkerCacheService.addActiveWorker(saved, openLog.getSite(), openLog.getClockInTimestamp()));

        return mapperService.toWorkerResponse(saved);
    }

    @Transactional(readOnly = true)
    public Worker getActiveWorkerOrThrow(Long workerId) {
        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.WORKER_NOT_FOUND, "Worker not found: " + workerId));
        if (!worker.isActive()) {
            throw BusinessException.badRequest(ErrorCode.WORKER_INACTIVE, "Worker is inactive: " + workerId);
        }
        return worker;
    }

    private void apply(Worker worker, WorkerCreateRequest request) {
        worker.setName(request.name());
        worker.setPhone(request.phone());
        worker.setDesignation(request.designation());
        worker.setDailyWageRate(request.dailyWageRate());
        worker.setActive(request.active() == null || request.active());
    }
}
