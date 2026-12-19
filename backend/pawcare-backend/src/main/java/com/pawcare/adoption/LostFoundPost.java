package com.pawcare.adoption;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "lost_found_posts")
public class LostFoundPost extends BaseEntity {
    private UUID userId;
    private String userName;
    /** LOST or FOUND */
    private String postType;
    private String animalType;
    private String petName;
    private String description;
    private String lastSeenLocation;
    private String city;
    private LocalDate seenAt;
    private String contactPhone;
    private String photoUrl;
    /** OPEN or RESOLVED */
    private String status;
}
