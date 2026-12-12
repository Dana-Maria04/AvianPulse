package com.avianpulse.api.controller;

import com.avianpulse.api.dto.SensorRequest;
import com.avianpulse.api.dto.SensorResponse;
import com.avianpulse.api.service.SensorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * REST endpoints for managing avian IoT devices (bird rings and cage sensors).
 */
@RestController
@RequestMapping("/api/sensors")
@RequiredArgsConstructor
public class SensorController {

    private final SensorService sensorService;

    // Route 4: register a new device for the authenticated breeder
    @PostMapping
    @PreAuthorize("hasRole('breeder')")
    public ResponseEntity<SensorResponse> register(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody SensorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sensorService.registerDevice(jwt, request));
    }

    // Route 5: list devices visible to the caller (own devices for breeders)
    @GetMapping
    public ResponseEntity<List<SensorResponse>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(sensorService.getVisibleDevices(jwt));
    }

    // Route 6: update a device configuration (owner only)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('breeder')")
    public ResponseEntity<SensorResponse> update(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable UUID id,
                                                 @Valid @RequestBody SensorRequest request) {
        return ResponseEntity.ok(sensorService.updateDevice(jwt, id, request));
    }

    // Route 7: deactivate a device (owner only, soft delete)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('breeder')")
    public ResponseEntity<SensorResponse> deactivate(@AuthenticationPrincipal Jwt jwt,
                                                     @PathVariable UUID id) {
        return ResponseEntity.ok(sensorService.deactivateDevice(jwt, id));
    }
}
