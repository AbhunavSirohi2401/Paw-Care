package com.pawcare.review;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Only verified service interactions (a completed appointment) can be reviewed. */
@Getter
@Setter
@Entity
@Table(name = "reviews")
public class Review extends BaseEntity {
    private String targetType;
    private UUID targetId;
    private UUID appointmentId;
    private UUID authorId;
    private String authorName;
    private int rating;
    private String comment;
}
