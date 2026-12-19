package com.pawcare.identity;

import com.pawcare.common.Enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public static final String PASSWORD_RULE = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$";
    public static final String PASSWORD_MSG = "Password must be 8-72 characters and contain letters and numbers";

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 30) String phone,
            @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MSG) String password,
            @Size(max = 80) String city,
            @Size(max = 80) String state,
            @Size(max = 80) String country,
            Role intendedRole) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record ForgotPasswordRequest(@NotBlank @Email String email) {}

    public record ResetPasswordRequest(@NotBlank String token,
                                       @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MSG) String newPassword) {}

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MSG) String newPassword) {}

    public record UpdateProfileRequest(@NotBlank @Size(max = 120) String fullName, @Size(max = 30) String phone,
                                       @Size(max = 80) String city, @Size(max = 80) String state,
                                       @Size(max = 80) String country, @Size(max = 500) String photoUrl,
                                       Boolean alertsOptIn) {}

    public record UserResponse(UUID id, String fullName, String email, String phone, String city, String state,
                               String country, String photoUrl, boolean active, boolean alertsOptIn,
                               List<String> roles, Instant lastLoginAt, Instant createdAt) {
        public static UserResponse of(User u) {
            return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getCity(), u.getState(),
                    u.getCountry(), u.getPhotoUrl(), u.isActive(), u.isAlertsOptIn(),
                    u.getRoles().stream().map(Enum::name).sorted().toList(), u.getLastLoginAt(), u.getCreatedAt());
        }
    }

    public record AuthResponse(String accessToken, String refreshToken, long expiresInSeconds, UserResponse user) {}

    public record MessageResponse(String message) {}
}
