package com.pawcare.identity;

import com.pawcare.common.ApiException;
import com.pawcare.identity.AuthDtos.*;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AuthContext auth;

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/auth/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return authService.refresh(req.refreshToken());
    }

    @PostMapping("/auth/logout")
    public MessageResponse logout(@Valid @RequestBody RefreshRequest req) {
        authService.logout(req.refreshToken());
        return new MessageResponse("Logged out");
    }

    @PostMapping("/auth/forgot-password")
    public MessageResponse forgot(@Valid @RequestBody ForgotPasswordRequest req) {
        authService.forgotPassword(req.email());
        return new MessageResponse("If an account exists for this email, a reset link has been sent.");
    }

    @PostMapping("/auth/reset-password")
    public MessageResponse reset(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return new MessageResponse("Password updated. You can now log in.");
    }

    @GetMapping("/users/me")
    public UserResponse me() {
        return UserResponse.of(users.findById(auth.userId()).orElseThrow(() -> ApiException.notFound("User")));
    }

    @PutMapping("/users/me")
    @org.springframework.transaction.annotation.Transactional
    public UserResponse updateMe(@Valid @RequestBody UpdateProfileRequest req) {
        User u = users.findById(auth.userId()).orElseThrow(() -> ApiException.notFound("User"));
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone());
        u.setCity(req.city());
        u.setState(req.state());
        u.setCountry(req.country());
        u.setPhotoUrl(req.photoUrl());
        if (req.alertsOptIn() != null) u.setAlertsOptIn(req.alertsOptIn());
        return UserResponse.of(u);
    }

    @PostMapping("/users/me/password")
    public MessageResponse changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(auth.userId(), req);
        return new MessageResponse("Password changed. Other sessions were signed out.");
    }

    @PostMapping("/users/me/deactivate")
    @org.springframework.transaction.annotation.Transactional
    public MessageResponse deactivate() {
        User u = users.findById(auth.userId()).orElseThrow(() -> ApiException.notFound("User"));
        u.setActive(false);
        refreshTokens.revokeAllForUser(u.getId());
        return new MessageResponse("Account deactivated");
    }

    @PostMapping("/auth/session")
    public AuthResponse session() {
        return authService.reissue(auth.userId());
    }
}
