package com.pawcare.pet;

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
@Table(name = "pets")
public class Pet extends BaseEntity {
    private UUID ownerId;
    private String name;
    private String animalType;
    private String breed;
    private String gender;
    private LocalDate dateOfBirth;
    private BigDecimal weightKg;
    private String colour;
    private String photoUrl;
    private String microchipNumber;
    private String allergies;
    private String existingConditions;
    private String currentMedications;
}
