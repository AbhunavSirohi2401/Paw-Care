package com.pawcare.disease;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A reviewed alert. Every public alert shows its verification status, sources and last update. */
@Getter
@Setter
@Entity
@Table(name = "disease_alerts")
public class DiseaseAlert extends BaseEntity {
    private UUID reportId;
    private String title;
    private String diseaseName;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> species = new ArrayList<>();

    private String symptoms;
    private String transmission;
    private String preventiveMeasures;
    private String vaccinationInfo;
    private String recommendedActions;
    private String city;
    private String state;
    private String regionLabel;
    /** SUSPECTED, VERIFIED, CONFIRMED, RESOLVED */
    private String status;
    /** LOW, MEDIUM, HIGH */
    private String severity;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> sources = new ArrayList<>();

    private boolean published;
    private Instant publishedAt;
    private UUID publishedBy;
}
