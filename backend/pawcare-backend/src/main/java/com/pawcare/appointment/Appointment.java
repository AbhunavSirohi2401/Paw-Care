package com.pawcare.appointment;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "appointments")
public class Appointment extends BaseEntity {
    public static final Set<String> ACTIVE = Set.of("PENDING", "CONFIRMED", "RESCHEDULED");

    private UUID petId;
    private UUID ownerId;
    private UUID doctorId;
    private UUID hospitalId;
    private String petName;
    private String ownerName;
    private String doctorName;
    private String consultationType;
    private Instant startTime;
    private Instant endTime;
    /** PENDING, CONFIRMED, REJECTED, CANCELLED, RESCHEDULED, COMPLETED, NO_SHOW */
    private String status;
    private String reason;
    private String doctorNotes;
    private String cancelReason;
    private BigDecimal fee;
    /** PAY_AT_CLINIC, PAID, REFUND_PENDING, REFUNDED */
    private String paymentStatus;
    private boolean reviewed;
    private boolean reminderSent;

    public boolean isActive() {
        return ACTIVE.contains(status);
    }
}
