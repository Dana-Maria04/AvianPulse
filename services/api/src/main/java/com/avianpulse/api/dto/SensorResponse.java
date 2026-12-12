package com.avianpulse.api.dto;

import com.avianpulse.api.model.Sensor;
import com.avianpulse.api.model.SensorCategory;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for exposing sensor details over REST without leaking JPA entity internals.
 * Uses a Java 21 `record` for an immutable, zero-boilerplate data carrier.
 */
public record SensorResponse(
    UUID id,
    UUID ownerId,
    SensorCategory category,
    String metricType,
    boolean active,
    String targetLabel,
    Instant createdAt
) {
    public static SensorResponse from(Sensor sensor) {
        return new SensorResponse(
            sensor.getId(),
            sensor.getOwner().getId(),
            sensor.getCategory(),
            sensor.getMetricType(),
            sensor.isActive(),
            sensor.getTargetLabel(),
            sensor.getCreatedAt()
        );
    }
}
