package com.jobfinder.auth;

import com.jobfinder.common.Enums.TokenType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {
    Optional<VerificationToken> findByTokenAndTokenType(String token, TokenType tokenType);
}
