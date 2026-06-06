package com.prasant.attendance.controller;

import com.prasant.attendance.dto.OvertimeSummaryResponse;
import com.prasant.attendance.dto.SettlementResponse;
import com.prasant.attendance.exception.BusinessException;
import com.prasant.attendance.exception.ErrorCode;
import com.prasant.attendance.service.OvertimeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/overtime")
public class OvertimeController {
    private final OvertimeService overtimeService;

    public OvertimeController(OvertimeService overtimeService) {
        this.overtimeService = overtimeService;
    }

    @GetMapping("/summary/{workerId}")
    public OvertimeSummaryResponse summary(@PathVariable Long workerId, @RequestParam String month) {
        return overtimeService.getMonthlySummary(workerId, parseMonth(month));
    }

    @PostMapping("/settle/{workerId}")
    public SettlementResponse settle(@PathVariable Long workerId, @RequestParam String month) {
        return overtimeService.settle(workerId, parseMonth(month));
    }

    private YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "month must be in YYYY-MM format");
        }
    }
}
