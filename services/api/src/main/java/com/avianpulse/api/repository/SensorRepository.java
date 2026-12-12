package com.avianpulse.api.repository;

import com.avianpulse.api.model.Sensor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Persistence queries for IoT avian sensors.
 */
public interface SensorRepository extends JpaRepository<Sensor, UUID> {

    List<Sensor> findByOwnerIdAndActiveTrue(UUID ownerId);

    List<Sensor> findByOwnerIdInAndActiveTrue(Collection<UUID> ownerIds);

    List<Sensor> findByActiveTrue();
}
