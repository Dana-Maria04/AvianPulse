package com.avianpulse.api.repository;

import com.avianpulse.api.model.User;
import com.avianpulse.api.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for `User` entities.
 * Spring generates the concrete SQL implementation at runtime.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    // Derived query: SELECT * FROM users WHERE role = ?
    List<User> findByRole(UserRole role);
}
