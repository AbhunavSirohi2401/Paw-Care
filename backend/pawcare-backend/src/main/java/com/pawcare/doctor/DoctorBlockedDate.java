package com.pawcare.doctor;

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
@Table(name = "doctor_blocked_dates")
public class DoctorBlockedDate extends BaseEntity {
    private UUID doctorId;
    private LocalDate blockedDate;
    private String reason;
}
