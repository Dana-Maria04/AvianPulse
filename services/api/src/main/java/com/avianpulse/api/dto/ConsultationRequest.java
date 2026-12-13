package com.avianpulse.api.dto;

import com.avianpulse.api.model.ConsultationType;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/**
 * Input payload sent by a breeder to book a veterinary consultation (VIDEO or IN_CLINIC).
 */
public record ConsultationRequest(
    @NotNull
    UUID vetId,

    UUID sensorId,

    @NotNull
    Instant scheduledAt,

    ConsultationType type
){}