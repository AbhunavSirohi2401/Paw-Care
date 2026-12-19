package com.pawcare.identity;

import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.Role;
import com.pawcare.config.AppProperties;
import com.pawcare.identity.AuthDtos.*;
import com.pawcare.notification.NotificationService;
import com.pawcare.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private static final Set<Role> SELF_SERVICE_ROLES = Set.of(Role.PET_OWNER, Role.DOCTOR, Role.ORG_MANAGER, Role.SELLER);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService audit;
    private final NotificationService notifications;
    private final AppProperties props;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("An account with this email already exists");
        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setEmail(email);
        u.setPhone(req.phone());
        u.setCity(req.city());
        u.setState(req.state());
        u.setCountry(req.country() == null ? "India" : req.country());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.getRoles().add(Role.PET_OWNER);
        if (req.intendedRole() != null) {
            if (!SELF_SERVICE_ROLES.contains(req.intendedRole())) {
                throw ApiException.badRequest("This role can only be granted by an administrator");
            }
            u.getRoles().add(req.intendedRole());
        }
        u.setLastLoginAt(Instant.now());
        users.save(u);
        audit.logAs(u.getId(), u.getEmail(), "USER_REGISTERED", "User", u.getId(), "roles=" + u.getRoles());
        notifications.notify(u.getId(), "REGISTRATION", "Welcome to PawCare!",
                "Your account is ready. Add your pets to start booking appointments.", "/pets");
        notifications.email(u.getEmail(), "Welcome to PawCare", "Hi " + u.getFullName() + ", your PawCare account is ready.");
        return issueTokens(u);
    }

    @Transactional(noRollbackFor = {BadCredentialsException.class, ApiException.class})
    public AuthResponse login(LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email().trim()).orElse(null);
        if (u == null || !passwordEncoder.matches(req.password(), u.getPasswordHash())) {
            audit.logAs(u == null ? null : u.getId(), req.email(), "LOGIN_FAILED", "User", u == null ? null : u.getId(), null);
            throw new BadCredentialsException("Invalid email or password");
        }
        if (!u.isActive()) throw ApiException.forbidden("This account has been deactivated");
        u.setLastLoginAt(Instant.now());
        audit.logAs(u.getId(), u.getEmail(), "LOGIN", "User", u.getId(), null);
        return issueTokens(u);
    }

    /** Rotates refresh tokens. Re-use of a revoked token revokes every session of that user. */
    // noRollbackFor: the "revoke all sessions" write on token reuse must persist even though we reject the request.
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refresh(String rawToken) {
        RefreshToken token = refreshTokens.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired, please log in again"));
        if (token.isRevoked()) {
            refreshTokens.revokeAllForUser(token.getUserId());
            audit.logAs(token.getUserId(), null, "REFRESH_TOKEN_REUSE", "User", token.getUserId(), "all sessions revoked");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired, please log in again");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired, please log in again");
        }
        token.setRevoked(true);
        User u = users.findById(token.getUserId()).orElseThrow(() -> ApiException.notFound("User"));
        if (!u.isActive()) throw ApiException.forbidden("This account has been deactivated");
        return issueTokens(u);
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByTokenHash(sha256(rawToken)).ifPresent(t -> t.setRevoked(true));
    }

    @Transactional
    public void forgotPassword(String email) {
        users.findByEmailIgnoreCase(email.trim()).ifPresent(u -> {
            String raw = randomToken();
            PasswordResetToken t = new PasswordResetToken();
            t.setUserId(u.getId());
            t.setTokenHash(sha256(raw));
            t.setExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
            resetTokens.save(t);
            String link = props.frontendUrl() + "/reset-password?token=" + raw;
            boolean sent = notifications.email(u.getEmail(), "Reset your PawCare password",
                    "Use this link within 30 minutes to reset your password: " + link);
            if (!sent && props.demoMode()) log.info("Password reset link for {} (email not configured): {}", u.getEmail(), link);
            else if (!sent) log.warn("Password reset requested by {} but email is not configured (set BREVO_API_KEY or SMTP_HOST)", u.getEmail());
            audit.logAs(u.getId(), u.getEmail(), "PASSWORD_RESET_REQUESTED", "User", u.getId(), null);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        PasswordResetToken t = resetTokens.findByTokenHash(sha256(req.token()))
                .filter(x -> !x.isUsed() && x.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> ApiException.badRequest("This reset link is invalid or has expired"));
        t.setUsed(true);
        User u = users.findById(t.getUserId()).orElseThrow(() -> ApiException.notFound("User"));
        u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        refreshTokens.revokeAllForUser(u.getId());
        audit.logAs(u.getId(), u.getEmail(), "PASSWORD_RESET", "User", u.getId(), null);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest req) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (!passwordEncoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        refreshTokens.revokeAllForUser(u.getId());
        audit.logAs(u.getId(), u.getEmail(), "PASSWORD_CHANGED", "User", u.getId(), null);
    }

    /** Issue fresh tokens after a role change (e.g. doctor profile created) without forcing a re-login. */
    @Transactional
    public AuthResponse reissue(UUID userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        return issueTokens(u);
    }

    private AuthResponse issueTokens(User u) {
        String raw = randomToken();
        RefreshToken rt = new RefreshToken();
        rt.setUserId(u.getId());
        rt.setTokenHash(sha256(raw));
        rt.setExpiresAt(Instant.now().plus(props.jwt().refreshTokenDays(), ChronoUnit.DAYS));
        refreshTokens.save(rt);
        return new AuthResponse(jwtService.issueAccessToken(u), raw, jwtService.accessTokenSeconds(), UserResponse.of(u));
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeExpiredTokens() {
        refreshTokens.deleteExpired(Instant.now().minus(1, ChronoUnit.DAYS));
    }

    private static String randomToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
