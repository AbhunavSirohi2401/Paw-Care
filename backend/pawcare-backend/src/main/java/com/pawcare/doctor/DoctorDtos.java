package com.pawcare.doctor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class DoctorDtos {
    private DoctorDtos() {}

    public record DoctorProfileRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 160) String qualification,
            @NotBlank @Size(max = 80) String registrationNumber,
            @NotBlank @Size(max = 120) String specialization,
            @Min(0) @Max(70) int experienceYears,
            @Size(max = 4000) String bio,
            @Size(max = 500) String photoUrl,
            UUID hospitalId,
            @NotBlank @Size(max = 80) String city,
            @Size(max = 80) String state,
            @Size(max = 30) String phone,
            List<String> languages,
            @NotEmpty List<@Pattern(regexp = "IN_CLINIC|HOME_VISIT|ONLINE") String> consultationTypes,
            List<String> serviceAreas,
            @NotNull @DecimalMin("0") BigDecimal clinicFee,
            @DecimalMin("0") BigDecimal homeVisitFee,
            @DecimalMin("0") BigDecimal onlineFee,
            @Min(10) @Max(120) int slotMinutes) {}

    public record AvailabilityRule(
            @NotBlank @Pattern(regexp = "MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY") String dayOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotBlank @Pattern(regexp = "IN_CLINIC|HOME_VISIT|ONLINE") String consultationType) {}

    public record AvailabilityRequest(@NotNull List<@Valid AvailabilityRule> rules) {}

    public record BlockDateRequest(@NotNull LocalDate date, @Size(max = 200) String reason) {}

    public record DoctorCard(Doctor doctor, String hospitalName) {}
}
