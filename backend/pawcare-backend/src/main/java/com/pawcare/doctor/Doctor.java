package com.pawcare.doctor;

import com.pawcare.common.BaseEntity;
import com.pawcare.common.Enums.VerificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "doctors")
public class Doctor extends BaseEntity {
    private UUID userId;
    private String fullName;
    private String qualification;
    private String registrationNumber;
    private String specialization;
    private int experienceYears;
    private String bio;
    private String photoUrl;
    private UUID hospitalId;
    private String city;
    private String state;
    private String phone;
    private String email;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> languages = new ArrayList<>();

    /** IN_CLINIC, HOME_VISIT, ONLINE */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> consultationTypes = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> serviceAreas = new ArrayList<>();

    private BigDecimal clinicFee = BigDecimal.ZERO;
    private BigDecimal homeVisitFee = BigDecimal.ZERO;
    private BigDecimal onlineFee = BigDecimal.ZERO;
    private int slotMinutes = 30;

    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;
    private String verificationNotes;
    private BigDecimal rating = BigDecimal.ZERO;
    private int ratingCount;

    public BigDecimal feeFor(String consultationType) {
        return switch (consultationType) {
            case "HOME_VISIT" -> homeVisitFee;
            case "ONLINE" -> onlineFee;
            default -> clinicFee;
        };
    }
}
