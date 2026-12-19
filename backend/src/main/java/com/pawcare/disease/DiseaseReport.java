package com.pawcare.disease;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/** A community / veterinary report of a suspected disease incident. Never published automatically. */
@Getter
@Setter
@Entity
@Table(name = "disease_reports")
public class DiseaseReport extends BaseEntity {
    private UUID reporterId;
    private String reporterName;
    private String animalType;
    private String suspectedDisease;
    private String symptoms;
    private String location;
    private String city;
    private String state;
    private int affectedCount = 1;
    private LocalDate dateObserved;
    private String supportingInfo;
    private String photoUrl;
    /** SUBMITTED, UNDER_REVIEW, SUSPECTED, VERIFIED, CONFIRMED, RESOLVED, REJECTED */
    private String status;
    private String reviewerNotes;
    private UUID reviewedBy;
}
