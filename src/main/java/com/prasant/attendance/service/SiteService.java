package com.prasant.attendance.service;

import com.prasant.attendance.dto.SiteCreateRequest;
import com.prasant.attendance.dto.SiteResponse;
import com.prasant.attendance.entity.Site;
import com.prasant.attendance.exception.BusinessException;
import com.prasant.attendance.exception.ErrorCode;
import com.prasant.attendance.repository.SiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SiteService {
    private final SiteRepository siteRepository;
    private final MapperService mapperService;

    public SiteService(SiteRepository siteRepository, MapperService mapperService) {
        this.siteRepository = siteRepository;
        this.mapperService = mapperService;
    }

    @Transactional
    public SiteResponse create(SiteCreateRequest request) {
        Site site = new Site();
        apply(site, request);
        return mapperService.toSiteResponse(siteRepository.save(site));
    }

    @Transactional
    public SiteResponse update(Long siteId, SiteCreateRequest request) {
        Site site = siteRepository.findById(siteId)
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.SITE_NOT_FOUND, "Site not found: " + siteId));
        apply(site, request);
        return mapperService.toSiteResponse(siteRepository.save(site));
    }

    @Transactional(readOnly = true)
    public Site getActiveSiteOrThrow(Long siteId) {
        Site site = siteRepository.findById(siteId)
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.SITE_NOT_FOUND, "Site not found: " + siteId));
        if (!site.isActive()) {
            throw BusinessException.badRequest(ErrorCode.SITE_INACTIVE, "Site is inactive: " + siteId);
        }
        return site;
    }

    private void apply(Site site, SiteCreateRequest request) {
        site.setSiteName(request.siteName());
        site.setLocation(request.location());
        site.setActive(request.active() == null || request.active());
    }
}
