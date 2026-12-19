package com.pawcare.organization;

import com.pawcare.common.BaseEntity;
import com.pawcare.common.Enums.OrgType;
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

/** Shared organization foundation for hospitals, laboratories, pharmacies, welfare hubs and service providers. */
@Getter
@Setter
@Entity
@Table(name = "organizations")
public class Organization extends BaseEntity {
    @Enumerated(EnumType.STRING)
    private OrgType type;
    private String name;
    private String description;
    private String registrationNumber;
    private String address;
    private String city;
    private String state;
    private String phone;
    private String email;
    private String website;
    private String openingHours;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> facilities = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> animalTypes = new ArrayList<>();

    private boolean emergencyServices;
    private boolean homeService;
    private boolean onlineConsultation;
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;
    private String verificationNotes;
    private BigDecimal rating = BigDecimal.ZERO;
    private int ratingCount;
    private UUID ownerId;
}
