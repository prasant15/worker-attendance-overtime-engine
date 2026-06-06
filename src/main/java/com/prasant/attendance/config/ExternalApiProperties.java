package com.prasant.attendance.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.external")
public class ExternalApiProperties {
    private String minimumWageApiUrl;
    private int connectTimeoutMs = 2000;
    private int readTimeoutMs = 3000;

    public String getMinimumWageApiUrl() {
        return minimumWageApiUrl;
    }

    public void setMinimumWageApiUrl(String minimumWageApiUrl) {
        this.minimumWageApiUrl = minimumWageApiUrl;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }
}
