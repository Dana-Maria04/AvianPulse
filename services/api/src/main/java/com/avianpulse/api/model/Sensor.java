package com.avianpulse.api.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sensors")
@Getter
@Setter
@NoArgsConstructor
public class Sensor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Lazy so it loads only when needed, optional=false to enforce that a sensor must belong to a user
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner; // foreign key

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SensorCategory category;

    @Column(name = "metric_type", nullable = false)
    private String metricType;

    @Column(name = "active", nullable = false)
    private boolean active = true;
    
    @Column(name = "target_label", nullable = false)
    private String targetLabel;

    @Setter(AccessLevel.NONE)
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Sensor(User owner, SensorCategory category, String metricType, String targetLabel) {
        this.owner = owner;
        this.category = category;
        this.metricType = metricType;
        this.targetLabel = targetLabel;
        this.createdAt = Instant.now();
    }
}
