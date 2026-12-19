package com.pawcare.organization;

import com.pawcare.common.ApiException;
import com.pawcare.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Organization-level authorization: members of an organization may manage it; admins may manage all. */
@Component
@RequiredArgsConstructor
public class OrgAccess {
    private final OrganizationMemberRepository members;
    private final AuthContext auth;

    public boolean isMember(UUID orgId) {
        return auth.userIdIfPresent().map(uid -> members.existsByOrganizationIdAndUserId(orgId, uid)).orElse(false);
    }

    public void requireMember(UUID orgId) {
        if (!auth.isAdmin() && !isMember(orgId)) {
            throw ApiException.forbidden("You are not a member of this organization");
        }
    }

    public List<UUID> myOrgIds() {
        return auth.userIdIfPresent().map(uid -> members.findByUserId(uid).stream()
                .map(OrganizationMember::getOrganizationId).toList()).orElse(List.of());
    }
}
