package com.jobfinder.auth;

import com.jobfinder.common.Enums.AlertFrequency;
import com.jobfinder.common.Enums.Role;
import com.jobfinder.common.Enums.TokenType;
import com.jobfinder.common.TokenUtil;
import com.jobfinder.config.AppProperties;
import com.jobfinder.notification.AlertPreference;
import com.jobfinder.notification.AlertPreferenceRepository;
import com.jobfinder.notification.EmailDeliveryService;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.CandidateProfileRepository;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final CandidateProfileRepository profileRepository;
    private final AlertPreferenceRepository alertPreferenceRepository;
    private final VerificationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailDeliveryService emailDeliveryService;
    private final AppProperties appProperties;

    public AuthService(
            UserRepository userRepository,
            CandidateProfileRepository profileRepository,
            AlertPreferenceRepository alertPreferenceRepository,
            VerificationTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailDeliveryService emailDeliveryService,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.alertPreferenceRepository = alertPreferenceRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailDeliveryService = emailDeliveryService;
        this.appProperties = appProperties;
    }

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(min = 2, max = 120) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required") @Size(min = 8, max = 72, message = "Password must be at least 8 characters") String password,
            Role role
    ) {}

    @Transactional
    public User register(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        Role assignedRole = (req.role() == Role.RECRUITER) ? Role.RECRUITER : Role.JOB_SEEKER;

        User user = new User();
        user.setEmail(req.email());
        user.setFullName(req.fullName());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(assignedRole);
        user.setEmailVerified(false);
        user.setEnabled(true);
        user = userRepository.save(user);

        CandidateProfile profile = new CandidateProfile();
        profile.setUser(user);
        profileRepository.save(profile);

        AlertPreference prefs = new AlertPreference();
        prefs.setUser(user);
        prefs.setEnabled(true);
        prefs.setFrequency(AlertFrequency.INSTANT);
        prefs.setMinMatchScore(60);
        prefs.setUnsubscribeToken(TokenUtil.hmacSha256(appProperties.hmacSecret(), "unsub:" + user.getId() + ":" + user.getEmail()));
        alertPreferenceRepository.save(prefs);

        VerificationToken vt = createToken(user, TokenType.EMAIL_VERIFY,
                Instant.now().plus(appProperties.security().verificationTokenHours(), ChronoUnit.HOURS));

        String verifyUrl = appProperties.baseUrl() + "/auth/verify?token=" + vt.getToken();
        emailDeliveryService.sendVerificationEmail(user.getEmail(), user.getFullName(), verifyUrl);
        log.info("Registered user {} ({}) — verify URL: {}", user.getEmail(), assignedRole, verifyUrl);
        return user;
    }

    @Transactional
    public void resendVerificationEmail(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        if (user.isEmailVerified()) {
            return;
        }
        VerificationToken vt = createToken(user, TokenType.EMAIL_VERIFY,
                Instant.now().plus(appProperties.security().verificationTokenHours(), ChronoUnit.HOURS));
        String verifyUrl = appProperties.baseUrl() + "/auth/verify?token=" + vt.getToken();
        emailDeliveryService.sendVerificationEmail(user.getEmail(), user.getFullName(), verifyUrl);
        log.info("Resent verification email to {}", user.getEmail());
    }

    @Transactional
    public boolean verifyEmail(String token) {
        Optional<VerificationToken> opt = tokenRepository.findByTokenAndTokenType(token, TokenType.EMAIL_VERIFY);
        if (opt.isEmpty() || !opt.get().isValid()) {
            return false;
        }
        VerificationToken vt = opt.get();
        vt.setUsedAt(Instant.now());
        User user = vt.getUser();
        user.setEmailVerified(true);
        tokenRepository.save(vt);
        userRepository.save(user);
        return true;
    }

    @Transactional
    public void requestPasswordReset(String email) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            VerificationToken vt = createToken(user, TokenType.PASSWORD_RESET,
                    Instant.now().plus(appProperties.security().resetTokenMinutes(), ChronoUnit.MINUTES));
            String resetUrl = appProperties.baseUrl() + "/auth/reset-password?token=" + vt.getToken();
            emailDeliveryService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), resetUrl);
            log.info("Password reset requested for {} — URL: {}", user.getEmail(), resetUrl);
        });
    }

    @Transactional
    public boolean resetPassword(String token, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        Optional<VerificationToken> opt = tokenRepository.findByTokenAndTokenType(token, TokenType.PASSWORD_RESET);
        if (opt.isEmpty() || !opt.get().isValid()) {
            return false;
        }
        VerificationToken vt = opt.get();
        vt.setUsedAt(Instant.now());
        User user = vt.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        tokenRepository.save(vt);
        userRepository.save(user);
        return true;
    }

    @Transactional
    public void recordFailedLogin(String email) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= appProperties.security().maxFailedAttempts()) {
                user.setLockedUntil(Instant.now().plus(appProperties.security().lockDurationMinutes(), ChronoUnit.MINUTES));
                log.warn("Temporarily locked account {} after {} failed attempts", email, attempts);
            }
            userRepository.save(user);
        });
    }

    @Transactional
    public void recordSuccessfulLogin(String email) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            if (user.getFailedAttempts() > 0 || user.getLockedUntil() != null) {
                user.setFailedAttempts(0);
                user.setLockedUntil(null);
                userRepository.save(user);
            }
        });
    }

    private VerificationToken createToken(User user, TokenType type, Instant expiresAt) {
        VerificationToken vt = new VerificationToken();
        vt.setUser(user);
        vt.setToken(TokenUtil.randomToken(24));
        vt.setTokenType(type);
        vt.setExpiresAt(expiresAt);
        return tokenRepository.save(vt);
    }
}
