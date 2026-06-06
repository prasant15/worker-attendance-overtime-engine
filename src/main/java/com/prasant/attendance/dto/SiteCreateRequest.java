package com.prasant.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SiteCreateRequest(
        @NotBlank @Size(max = 150) String siteName,
        @NotBlank @Size(max = 255) String location,
        Boolean active
) {
}
