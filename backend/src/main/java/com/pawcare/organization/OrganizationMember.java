package com.pawcare.organization;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "organization_members")
public class OrganizationMember extends BaseEntity {
    private UUID organizationId;
    private UUID userId;
    /** OWNER, ADMIN or STAFF */
    private String memberRole;
}
