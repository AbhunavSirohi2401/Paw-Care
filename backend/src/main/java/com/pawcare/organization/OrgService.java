package com.pawcare.organization;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** A service offered by an organization: grooming, boarding, training, hospital facility, etc. */
@Getter
@Setter
@Entity
@Table(name = "org_services")
public class OrgService extends BaseEntity {
    private UUID organizationId;
    private String name;
    /** GROOMING, BATHING, TRAINING, BOARDING, WALKING, SITTING, TRANSPORT, MEDICAL, OTHER */
    private String category;
    private String description;
    private BigDecimal price;
    private Integer durationMinutes;
}
