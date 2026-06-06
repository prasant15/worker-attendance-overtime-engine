package com.prasant.attendance.service;

import com.prasant.attendance.dto.AttendanceLogResponse;
import com.prasant.attendance.dto.OvertimeLineResponse;
import com.prasant.attendance.dto.SiteResponse;
import com.prasant.attendance.dto.WorkerResponse;
import com.prasant.attendance.entity.AttendanceLog;
import com.prasant.attendance.entity.OvertimeEntry;
import com.prasant.attendance.entity.Site;
import com.prasant.attendance.entity.Worker;
import org.springframework.stereotype.Component;

@Component
public class MapperService {
    public WorkerResponse toWorkerResponse(Worker worker) {
        return new WorkerResponse(
                worker.getId(),
                worker.getName(),
                worker.getPhone(),
                worker.getDesignation(),
                worker.getDailyWageRate(),
                worker.isActive()
        );
    }

    public SiteResponse toSiteResponse(Site site) {
        return new SiteResponse(site.getId(), site.getSiteName(), site.getLocation(), site.isActive());
    }

    public AttendanceLogResponse toAttendanceResponse(AttendanceLog log) {
        return new AttendanceLogResponse(
                log.getId(),
                log.getWorker().getId(),
                log.getWorker().getName(),
                log.getSite().getId(),
                log.getSite().getSiteName(),
                log.getClockInTimestamp(),
                log.getClockOutTimestamp(),
                log.getTotalHoursWorked(),
                log.getOvertimeHours(),
                log.isFlagged()
        );
    }

    public OvertimeLineResponse toOvertimeLineResponse(OvertimeEntry entry) {
        return new OvertimeLineResponse(
                entry.getId(),
                entry.getAttendance().getId(),
                entry.getDate(),
                entry.getOvertimeHours(),
                entry.getOvertimeRateApplied(),
                entry.getAmount(),
                entry.getSettlementStatus()
        );
    }
}
