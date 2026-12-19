package com.pawcare.marketplace;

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
@Table(name = "marketplace_listings")
public class Listing extends BaseEntity {
    private UUID sellerId;
    private String sellerName;
    private String title;
    private String description;
    private String animalType;
    private String breed;
    private Integer ageMonths;
    private String gender;
    private String city;
    private String state;
    private String healthInfo;
    private boolean vaccinated;
    private BigDecimal price;
    private String photoUrl;
    private String contactPhone;
    /** DRAFT, PENDING_APPROVAL, APPROVED, REJECTED, SOLD, REHOMED, EXPIRED, SUSPENDED */
    private String status;
    private String moderationNotes;
    private int reportCount;
    private LocalDate expiresAt;
}
