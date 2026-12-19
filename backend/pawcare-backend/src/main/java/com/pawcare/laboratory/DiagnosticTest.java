package com.pawcare.laboratory;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "diagnostic_tests")
public class DiagnosticTest extends BaseEntity {
    private UUID laboratoryId;
    private String name;
    /** BLOOD, URINE, STOOL, XRAY, ULTRASOUND, OTHER */
    private String category;
    private String description;
    private String sampleType;
    private BigDecimal price;
    private boolean homeCollection;
    private int turnaroundHours = 24;
}
