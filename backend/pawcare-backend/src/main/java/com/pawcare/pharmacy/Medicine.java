package com.pawcare.pharmacy;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "medicines")
public class Medicine extends BaseEntity {
    private UUID pharmacyId;
    private String name;
    private String manufacturer;
    private String category;
    private String description;
    private BigDecimal price;
    private int stock;
    private boolean prescriptionRequired;
    private String batchNumber;
    private LocalDate expiryDate;
    private String photoUrl;

    @Version
    private int version;
}
