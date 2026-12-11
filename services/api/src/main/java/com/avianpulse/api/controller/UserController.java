package com.avianpulse.api.controller;

import com.avianpulse.api.dto.UserResponse;
import com.avianpulse.api.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for user identity synchronization, profile retrieval, and veterinarian discovery.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * Route 1: Synchronizes the authenticated Keycloak user into PostgreSQL.
     */
    @PostMapping("/sync")
    public ResponseEntity<UserResponse> syncProfile(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(userService.syncUser(jwt));
    }

    /**
     * Route 2: Returns the currently authenticated user's profile.
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(userService.getCurrentUser(jwt));
    }

    /**
     * Route 3: Lists all available avian veterinarians (restricted to breeders).
     */
    @GetMapping("/vets")
    @PreAuthorize("hasRole('breeder')")
    public ResponseEntity<List<UserResponse>> listVeterinarians() {
        return ResponseEntity.ok(userService.listVeterinarians());
    }
}
