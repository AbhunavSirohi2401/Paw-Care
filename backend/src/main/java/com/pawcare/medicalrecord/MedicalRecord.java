package com.pawcare.medicalrecord;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "medical_records")
public class MedicalRecord extends BaseEntity {
    private UUID petId;
    /** CONSULTATION, VACCINATION, LAB_REPORT, SURGERY, ALLERGY, MEDICATION, WEIGHT, DOCUMENT, NOTE */
    private String recordType;
    private String title;
    private String description;
    private LocalDate recordDate;
    private UUID doctorId;
    private String doctorName;
    private UUID appointmentId;
    private String attachmentUrl;
    private BigDecimal weightKg;
    private UUID createdBy;
}
