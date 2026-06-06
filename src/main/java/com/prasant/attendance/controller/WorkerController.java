package com.prasant.attendance.controller;

import com.prasant.attendance.dto.WorkerCreateRequest;
import com.prasant.attendance.dto.WorkerResponse;
import com.prasant.attendance.service.WorkerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workers")
public class WorkerController {
    private final WorkerService workerService;

    public WorkerController(WorkerService workerService) {
        this.workerService = workerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkerResponse create(@Valid @RequestBody WorkerCreateRequest request) {
        return workerService.create(request);
    }

    @PutMapping("/{workerId}")
    public WorkerResponse update(@PathVariable Long workerId, @Valid @RequestBody WorkerCreateRequest request) {
        return workerService.update(workerId, request);
    }
}
