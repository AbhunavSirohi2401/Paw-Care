package com.pawcare.medicalrecord;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/** Reminder based on the veterinarian's prescribed schedule (not a hard-coded universal schedule). */
@Getter
@Setter
@Entity
@Table(name = "vaccination_reminders")
public class VaccinationReminder extends BaseEntity {
    private UUID petId;
    private String title;
    /** VACCINATION, BOOSTER, DEWORMING, CHECKUP, FOLLOW_UP, MEDICATION */
    private String reminderType;
    private LocalDate dueDate;
    private String notes;
    /** PENDING, DONE, DISMISSED */
    private String status = "PENDING";
    private boolean notified;
    private UUID createdBy;
}
