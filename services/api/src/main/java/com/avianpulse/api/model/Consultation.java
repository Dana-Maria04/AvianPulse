package com.avianpulse.api.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Relational entity for a scheduled or completed avian consultation (VIDEO or IN_CLINIC).
 */
@Entity
@Table(name = "consultations")
@Getter
@Setter
@NoArgsConstructor
public class Consultation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Breeder who booked the appointment
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "breeder_id", nullable = false)
    private User breeder;

    // Assigned avian veterinarian
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vet_id", nullable = false)
    private User vet;

    // Optional bird ring or cage sensor attached to this consultation
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "sensor_id", nullable = true)
    private Sensor sensor;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConsultationType type = ConsultationType.VIDEO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConsultationStatus status = ConsultationStatus.PENDING;

    // Populated automatically for VIDEO consultations; null for IN_CLINIC visits
    @Column(name = "video_link")
    private String videoLink;

    @Column(name = "clinical_notes", columnDefinition = "TEXT")
    private String clinicalNotes;

    @Column(columnDefinition = "TEXT")
    private String diagnosis;

    @Setter(AccessLevel.NONE)
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Consultation(
        User breeder,
        User vet,
        Sensor sensor,
        Instant scheduledAt,
        ConsultationType type,
        String videoLink
    ) {
        this.breeder = breeder;
        this.vet = vet;
        this.sensor = sensor;
        this.scheduledAt = scheduledAt;
        this.type = type;
        this.status = ConsultationStatus.PENDING;
        this.videoLink = videoLink;
        this.createdAt = Instant.now();
    }
}
