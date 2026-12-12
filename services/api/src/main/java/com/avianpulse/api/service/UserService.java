package com.avianpulse.api.service;

import com.avianpulse.api.dto.UserResponse;
import com.avianpulse.api.model.User;
import com.avianpulse.api.model.UserRole;
import com.avianpulse.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Business logic for synchronizing Keycloak identities into PostgreSQL and querying user profiles.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    /**
     * Creates or updates the user's relational profile from Keycloak JWT claims.
     * Guarantees automatic profile provisioning on first login.
     */
    @Transactional
    public User syncUserEntity(Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        String username = jwt.getClaimAsString("preferred_username");
        String email = jwt.getClaimAsString("email");
        String fullName = jwt.getClaimAsString("name");

        if (username == null || username.isBlank()) {
            username = userId.toString();
        }
        if (email == null || email.isBlank()) {
            email = username + "@avianpulse.local";
        }
        if (fullName == null || fullName.isBlank()) {
            fullName = username;
        }

        UserRole role = extractRole(jwt);

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            user = new User(userId, username, email, fullName, role);
        } else {
            user.setUsername(username);
            user.setEmail(email);
            user.setFullName(fullName);
            user.setRole(role);
        }

        return userRepository.save(user);
    }

    @Transactional
    public UserResponse syncUser(Jwt jwt) {
        return UserResponse.from(syncUserEntity(jwt));
    }

    /**
     * Returns the existing User entity or auto-provisions it from JWT claims if missing.
     */
    @Transactional
    public User getOrCreateUserEntity(Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return userRepository.findById(userId)
            .orElseGet(() -> syncUserEntity(jwt));
    }

    /**
     * Returns the authenticated user's profile, auto-provisioning it if not yet synced.
     */
    @Transactional
    public UserResponse getCurrentUser(Jwt jwt) {
        return UserResponse.from(getOrCreateUserEntity(jwt));
    }

    /**
     * Lists all registered avian veterinarians available for consultation booking.
     */
    @Transactional(readOnly = true)
    public List<UserResponse> listVeterinarians() {
        return userRepository.findByRole(UserRole.VETERINARIAN).stream()
            .map(UserResponse::from)
            .toList();
    }

    @SuppressWarnings("unchecked")
    private UserRole extractRole(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof List<?> roles) {
            if (roles.contains("veterinarian")) {
                return UserRole.VETERINARIAN;
            }
            if (roles.contains("breeder")) {
                return UserRole.BREEDER;
            }
        }
        throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "JWT does not contain a valid application role (breeder or veterinarian)"
        );
    }
}
