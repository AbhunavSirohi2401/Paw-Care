package com.pawcare.doctor;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;
import java.util.UUID;

/** Weekly working-hours rule, e.g. MONDAY 10:00-13:00 IN_CLINIC. Bookable slots are generated from these rules. */
@Getter
@Setter
@Entity
@Table(name = "doctor_availability")
public class DoctorAvailability extends BaseEntity {
    private UUID doctorId;
    private String dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private String consultationType;
}
