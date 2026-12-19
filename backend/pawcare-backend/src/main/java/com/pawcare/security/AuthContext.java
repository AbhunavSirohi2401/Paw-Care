package com.pawcare.security;

import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.Role;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Access to the authenticated user taken from the validated JWT. */
@Component
public class AuthContext {

    public Optional<Jwt> jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) return Optional.of(jwt);
        return Optional.empty();
    }

    public UUID userId() {
        return jwt().map(j -> UUID.fromString(j.getSubject()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Login required"));
    }

    public Optional<UUID> userIdIfPresent() {
        return jwt().map(j -> UUID.fromString(j.getSubject()));
    }

    public String name() {
        return jwt().map(j -> j.getClaimAsString("name")).orElse(null);
    }

    public boolean hasRole(Role role) {
        return jwt().map(j -> {
            var roles = j.getClaimAsStringList("roles");
            return roles != null && roles.contains(role.name());
        }).orElse(false);
    }

    public boolean isAdmin() {
        return hasRole(Role.ADMIN);
    }

    public void requireRole(Role role) {
        if (!hasRole(role) && !isAdmin()) throw ApiException.forbidden("Requires role " + role);
    }
}
