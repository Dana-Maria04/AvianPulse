package com.avianpulse.api.dto;

import com.avianpulse.api.model.User;
import com.avianpulse.api.model.UserRole;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for exposing user profiles over REST without leaking JPA entity internals.
 * Uses a Java 21 `record` for an immutable, zero-boilerplate data carrier.
 */
public record UserResponse(
    UUID id,
    String username,
    String email,
    String fullName,
    UserRole role,
    Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getFullName(),
            user.getRole(),
            user.getCreatedAt()
        );
    }
}
