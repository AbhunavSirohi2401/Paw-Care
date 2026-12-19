package com.pawcare.pet;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PetDtos {
    private PetDtos() {}

    public record PetRequest(@NotBlank @Size(max = 80) String name,
                             @NotBlank String animalType,
                             @Size(max = 80) String breed,
                             String gender,
                             @PastOrPresent LocalDate dateOfBirth,
                             @DecimalMin("0") @DecimalMax("2000") BigDecimal weightKg,
                             @Size(max = 60) String colour,
                             @Size(max = 500) String photoUrl,
                             @Size(max = 60) String microchipNumber,
                             @Size(max = 2000) String allergies,
                             @Size(max = 2000) String existingConditions,
                             @Size(max = 2000) String currentMedications) {}

    public record MedicalRecordRequest(@NotBlank String recordType, @NotBlank @Size(max = 200) String title,
                                       @Size(max = 8000) String description, @NotNull LocalDate recordDate,
                                       @Size(max = 500) String attachmentUrl, BigDecimal weightKg) {}

    public record ReminderRequest(@NotBlank @Size(max = 200) String title, @NotBlank String reminderType,
                                  @NotNull LocalDate dueDate, @Size(max = 2000) String notes) {}

    public record PrescriptionItemRequest(@NotBlank String medicineName, String dosage, String frequency,
                                          String duration, String instructions) {}

    public record PrescriptionRequest(@NotNull List<@Valid PrescriptionItemRequest> items, String notes, Integer validDays) {}

    public record TimelineEntry(String kind, String title, String subtitle, LocalDate date, Instant at, String status,
                                UUID refId) {}
}
