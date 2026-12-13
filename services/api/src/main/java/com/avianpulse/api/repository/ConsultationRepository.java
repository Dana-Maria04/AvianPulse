package com.avianpulse.api.repository;

import com.avianpulse.api.model.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for avian telemedicine consultations.
 */
public interface ConsultationRepository extends JpaRepository<Consultation, UUID> {

    List<Consultation> findByBreederId(UUID breederId);

    List<Consultation> findByVetId(UUID vetId);
}