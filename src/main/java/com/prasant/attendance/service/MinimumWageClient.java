package com.prasant.attendance.service;

import com.prasant.attendance.config.ExternalApiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;

@Service
public class MinimumWageClient {
    private static final Logger log = LoggerFactory.getLogger(MinimumWageClient.class);

    private final RestTemplate restTemplate;
    private final ExternalApiProperties properties;

    public MinimumWageClient(RestTemplate restTemplate, ExternalApiProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    /**
     * This represents a slow external government API call from LF-205.
     * It is intentionally called before opening any DB transaction.
     */
    public BigDecimal fetchLatestRateSafely() {
        if (properties.getMinimumWageApiUrl() == null || properties.getMinimumWageApiUrl().isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            // For this assignment, we keep the client safe. If the configured API does not return a number,
            // the summary still works and logs the dependency failure.
            BigDecimal response = restTemplate.getForObject(properties.getMinimumWageApiUrl(), BigDecimal.class);
            return response == null ? BigDecimal.ZERO : response;
        } catch (RuntimeException ex) {
            log.warn("Minimum wage API unavailable: {}", ex.getMessage());
            return BigDecimal.ZERO;
        }
    }
}
