package com.prasant.attendance.dto;

public record SiteResponse(
        Long id,
        String siteName,
        String location,
        boolean active
) {
}
