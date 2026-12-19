package com.pawcare.appointment;

import com.pawcare.pet.PetDtos.PrescriptionItemRequest;
import com.pawcare.pet.PetDtos.ReminderRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AppointmentDtos {
    private AppointmentDtos() {}

    public record BookRequest(@NotNull UUID petId, @NotNull UUID doctorId, @NotNull Instant startTime,
                              @NotBlank @Pattern(regexp = "IN_CLINIC|HOME_VISIT|ONLINE") String consultationType,
                              @Size(max = 2000) String reason) {}

    public record RescheduleRequest(@NotNull Instant startTime) {}

    public record ReasonRequest(@Size(max = 1000) String reason) {}

    public record CompleteRequest(@NotBlank @Size(max = 8000) String notes,
                                  @Size(max = 500) String diagnosis,
                                  List<@Valid PrescriptionItemRequest> prescriptionItems,
                                  @Min(1) @Max(365) Integer prescriptionValidDays,
                                  List<@Valid ReminderRequest> reminders,
                                  @Size(max = 500) String recommendedLabTests) {}

    public record ReviewRequest(@Min(1) @Max(5) int rating, @Size(max = 2000) String comment) {}
}
