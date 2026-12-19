package com.pawcare.medicalrecord;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "prescription_items")
public class PrescriptionItem extends BaseEntity {
    private String medicineName;
    private String dosage;
    private String frequency;
    private String duration;
    private String instructions;
}
