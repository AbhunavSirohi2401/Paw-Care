package com.pawcare.adoption;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "adoption_applications")
public class AdoptionApplication extends BaseEntity {
    private UUID listingId;
    private UUID applicantId;
    private String applicantName;
    private String listingName;
    private UUID organizationId;
    private String message;
    private String homeType;
    private boolean hasOtherPets;
    private String phone;
    /** SUBMITTED, UNDER_REVIEW, INTERVIEW_SCHEDULED, APPROVED, REJECTED, COMPLETED, WITHDRAWN */
    private String status;
    private String orgNotes;
}
