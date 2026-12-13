package com.avianpulse.api.service;

import com.avianpulse.api.dto.SensorRequest;
import com.avianpulse.api.dto.SensorResponse;
import com.avianpulse.api.model.Sensor;
import com.avianpulse.api.model.User;
import com.avianpulse.api.model.UserRole;
import com.avianpulse.api.repository.ConsultationRepository;
import com.avianpulse.api.repository.SensorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Handles CRUD operations and ownership checks for avian IoT devices.
 */
@Service
@RequiredArgsConstructor
public class SensorService {

    private final SensorRepository sensorRepository;
    private final ConsultationRepository consultationRepository;
    private final UserService userService;

    @Transactional
    public SensorResponse registerDevice(Jwt jwt, SensorRequest req) {
        User owner = userService.getOrCreateUserEntity(jwt);
        Sensor device = new Sensor(owner, req.category(), req.metricType(), req.targetLabel());
        Sensor saved = sensorRepository.save(device);
        return SensorResponse.from(saved);
    }

    @Transactional
    public List<SensorResponse> getVisibleDevices(Jwt jwt) {
        User actor = userService.getOrCreateUserEntity(jwt);
        List<Sensor> devices;
        if (actor.getRole() == UserRole.VETERINARIAN) {
            // Veterinarians only see sensors belonging to breeders who booked consultations with them
            Set<UUID> patientOwnerIds = consultationRepository.findByVetId(actor.getId()).stream()
                .map(c -> c.getBreeder().getId())
                .collect(Collectors.toSet());
            devices = patientOwnerIds.isEmpty()
                ? List.of()
                : sensorRepository.findByOwnerIdInAndActiveTrue(patientOwnerIds);
        } else {
            devices = sensorRepository.findByOwnerIdAndActiveTrue(actor.getId());
        }
        return devices.stream().map(SensorResponse::from).toList();
    }

    @Transactional
    public SensorResponse updateDevice(Jwt jwt, UUID sensorId, SensorRequest req) {
        User actor = userService.getOrCreateUserEntity(jwt);
        Sensor device = findActiveOwnedSensor(sensorId, actor.getId());
        device.setCategory(req.category());
        device.setMetricType(req.metricType());
        device.setTargetLabel(req.targetLabel());
        return SensorResponse.from(sensorRepository.save(device));
    }

    @Transactional
    public SensorResponse deactivateDevice(Jwt jwt, UUID sensorId) {
        User actor = userService.getOrCreateUserEntity(jwt);
        Sensor device = findActiveOwnedSensor(sensorId, actor.getId());
        // Soft delete keeps telemetry history and consultation links intact
        device.setActive(false);
        return SensorResponse.from(sensorRepository.save(device));
    }

    private Sensor findActiveOwnedSensor(UUID sensorId, UUID actorId) {
        Sensor device = sensorRepository.findById(sensorId)
            .filter(Sensor::isActive)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sensor not found"));

        if (!device.getOwner().getId().equals(actorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this sensor");
        }
        return device;
    }
}
