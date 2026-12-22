package com.jobfinder.auth;

import com.jobfinder.common.Enums.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleAndEmailVerifiedTrueAndEnabledTrue(Role role);
    long countByRole(Role role);
}
