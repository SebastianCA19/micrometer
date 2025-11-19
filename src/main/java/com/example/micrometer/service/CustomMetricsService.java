package com.example.micrometer.service;

import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

@Service
public class CustomMetricsService {

    private final MeterRegistry meterRegistry;
    private final AtomicInteger activeUsers = new AtomicInteger(0);

    public CustomMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        initializeCustomMetrics();
    }

    private void initializeCustomMetrics() {
        Counter.builder("app.custom.requests")
                .description("Custom request counter")
                .tag("type", "business")
                .register(meterRegistry);

        Gauge.builder("app.active.users", activeUsers, AtomicInteger::get)
                .description("Number of active users")
                .register(meterRegistry);

        Timer.builder("app.custom.operation")
                .description("Custom operation timer")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);
    }

    public void recordCustomMetric(String metricName, double value) {
        meterRegistry.summary(metricName).record(value);
    }

    public void incrementActiveUsers() {
        activeUsers.incrementAndGet();
    }

    public void decrementActiveUsers() {
        activeUsers.decrementAndGet();
    }
}