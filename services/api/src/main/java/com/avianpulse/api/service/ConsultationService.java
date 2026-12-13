package com.avianpulse.api.service;

import com.avianpulse.api.dto.ConsultationCompleteRequest;
import com.avianpulse.api.dto.ConsultationRequest;
import com.avianpulse.api.dto.ConsultationResponse;
import com.avianpulse.api.model.Consultation;
import com.avianpulse.api.model.ConsultationStatus;
import com.avianpulse.api.model.ConsultationType;
import com.avianpulse.api.model.Sensor;
import com.avianpulse.api.model.User;
import com.avianpulse.api.model.UserRole;
import com.avianpulse.api.repository.ConsultationRepository;
import com.avianpulse.api.repository.SensorRepository;
import com.avianpulse.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Business logic for booking, listing, and completing avian consultations.
 */
@Service
@RequiredArgsConstructor
public class ConsultationService {

    private final ConsultationRepository consultationRepository;
    private final UserRepository userRepository;
    private final SensorRepository sensorRepository;
    private final UserService userService;

    @Transactional
    public ConsultationResponse bookAppointment(Jwt jwt, ConsultationRequest req) {
        User breeder = userService.getOrCreateUserEntity(jwt);

        User vet = userRepository.findById(req.vetId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Veterinarian not found"));
        if (vet.getRole() != UserRole.VETERINARIAN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected user is not a veterinarian");
        }

        Sensor attachedSensor = null;
        if (req.sensorId() != null) {
            attachedSensor = sensorRepository.findById(req.sensorId())
                .filter(Sensor::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sensor not found"));
            if (!attachedSensor.getOwner().getId().equals(breeder.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only attach your own sensors");
            }
        }

        ConsultationType mode = req.type() != null ? req.type() : ConsultationType.VIDEO;
        String videoLink = (mode == ConsultationType.VIDEO)
            ? "https://meet.avianpulse.local/" + UUID.randomUUID()
            : null;

        Consultation appointment = new Consultation(
            breeder,
            vet,
            attachedSensor,
            req.scheduledAt(),
            mode,
            videoLink
        );
        return ConsultationResponse.from(consultationRepository.save(appointment));
    }

    @Transactional
    public List<ConsultationResponse> getVisibleAppointments(Jwt jwt) {
        User actor = userService.getOrCreateUserEntity(jwt);
        List<Consultation> list = (actor.getRole() == UserRole.VETERINARIAN)
            ? consultationRepository.findByVetId(actor.getId())
            : consultationRepository.findByBreederId(actor.getId());
        return list.stream().map(ConsultationResponse::from).toList();
    }

    @Transactional
    public ConsultationResponse finalizeAppointment(Jwt jwt, UUID consultationId, ConsultationCompleteRequest req) {
        User actor = userService.getOrCreateUserEntity(jwt);
        Consultation appointment = consultationRepository.findById(consultationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consultation not found"));

        if (!appointment.getVet().getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned veterinarian can complete this consultation");
        }

        appointment.setClinicalNotes(req.clinicalNotes());
        appointment.setDiagnosis(req.diagnosis());
        appointment.setStatus(ConsultationStatus.COMPLETED);
        return ConsultationResponse.from(consultationRepository.save(appointment));
    }
}
