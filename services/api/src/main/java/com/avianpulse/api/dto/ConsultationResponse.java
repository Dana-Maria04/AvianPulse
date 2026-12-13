package com.avianpulse.api.dto;

import com.avianpulse.api.model.Consultation;
import com.avianpulse.api.model.ConsultationStatus;
import com.avianpulse.api.model.ConsultationType;

import java.time.Instant;
import java.util.UUID;

/**
 * Output payload for consultation details (exposes related IDs, never JPA entities).
 */
public record ConsultationResponse(
    UUID id,
    UUID breederId,
    UUID vetId,
    UUID sensorId,
    Instant scheduledAt,
    ConsultationType type,
    ConsultationStatus status,
    String videoLink,
    String clinicalNotes,
    String diagnosis,
    Instant createdAt
) {
    public static ConsultationResponse from(Consultation c) {
        return new ConsultationResponse(
            c.getId(),
            c.getBreeder().getId(),
            c.getVet().getId(),
            c.getSensor() != null ? c.getSensor().getId() : null,
            c.getScheduledAt(),
            c.getType(),
            c.getStatus(),
            c.getVideoLink(),
            c.getClinicalNotes(),
            c.getDiagnosis(),
            c.getCreatedAt()
        );
    }
}
