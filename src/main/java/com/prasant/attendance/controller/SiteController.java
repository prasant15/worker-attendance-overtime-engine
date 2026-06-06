package com.prasant.attendance.controller;

import com.prasant.attendance.dto.SiteCreateRequest;
import com.prasant.attendance.dto.SiteResponse;
import com.prasant.attendance.service.SiteService;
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
@RequestMapping("/api/sites")
public class SiteController {
    private final SiteService siteService;

    public SiteController(SiteService siteService) {
        this.siteService = siteService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SiteResponse create(@Valid @RequestBody SiteCreateRequest request) {
        return siteService.create(request);
    }

    @PutMapping("/{siteId}")
    public SiteResponse update(@PathVariable Long siteId, @Valid @RequestBody SiteCreateRequest request) {
        return siteService.update(siteId, request);
    }
}
