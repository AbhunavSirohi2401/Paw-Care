package com.pawcare.laboratory;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "lab_bookings")
public class LabBooking extends BaseEntity {
    private UUID petId;
    private UUID ownerId;
    private UUID laboratoryId;
    private UUID testId;
    private String petName;
    private String ownerName;
    private String testName;
    private String laboratoryName;
    private Instant scheduledAt;
    private boolean homeCollection;
    private String address;
    /** BOOKED, CONFIRMED, SAMPLE_COLLECTED, COMPLETED, CANCELLED */
    private String status;
    private BigDecimal price;
    private String reportSummary;
    private String reportUrl;
}
