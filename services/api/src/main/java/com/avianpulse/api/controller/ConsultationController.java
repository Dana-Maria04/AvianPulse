package com.avianpulse.api.controller;

import com.avianpulse.api.dto.ConsultationCompleteRequest;
import com.avianpulse.api.dto.ConsultationRequest;
import com.avianpulse.api.dto.ConsultationResponse;
import com.avianpulse.api.service.ConsultationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for veterinary consultations (VIDEO or IN_CLINIC).
 */
@RestController
@RequestMapping("/api/consultations")
@RequiredArgsConstructor
public class ConsultationController {

    private final ConsultationService consultationService;

    // Route 9: a breeder books a consultation with a veterinarian
    @PostMapping
    @PreAuthorize("hasRole('breeder')")
    public ResponseEntity<ConsultationResponse> book(@AuthenticationPrincipal Jwt jwt,
                                                     @Valid @RequestBody ConsultationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(consultationService.bookAppointment(jwt, request));
    }

    // Route 10: list consultations filtered by the caller's role
    @GetMapping
    public ResponseEntity<List<ConsultationResponse>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(consultationService.getVisibleAppointments(jwt));
    }

    // Route 11: the assigned veterinarian completes the consultation
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('veterinarian')")
    public ResponseEntity<ConsultationResponse> complete(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable UUID id,
                                                         @Valid @RequestBody ConsultationCompleteRequest request) {
        return ResponseEntity.ok(consultationService.finalizeAppointment(jwt, id, request));
    }
}
