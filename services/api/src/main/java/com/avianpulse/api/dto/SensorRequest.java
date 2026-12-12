package com.avianpulse.api.dto;

import com.avianpulse.api.model.SensorCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Input payload for registering or updating an IoT avian sensor.
 */
public record SensorRequest(
    @NotNull 
    SensorCategory category,
    
    @NotBlank 
    String metricType,
    
    @NotBlank 
    String targetLabel
) {}
