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
@Table(name = "adoption_listings")
public class AdoptionListing extends BaseEntity {
    private UUID organizationId;
    private String organizationName;
    /** ADOPTION or FOSTER */
    private String kind;
    private String name;
    private String animalType;
    private String breed;
    private Integer ageMonths;
    private String gender;
    private String healthStatus;
    private String vaccinationDetails;
    private String rescueBackground;
    private String city;
    private String requirements;
    private String photoUrl;
    /** AVAILABLE, RESERVED, ADOPTED, WITHDRAWN */
    private String status;
}
