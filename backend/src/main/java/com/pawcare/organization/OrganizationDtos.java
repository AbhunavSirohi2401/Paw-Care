package com.pawcare.organization;

import com.pawcare.common.Enums.OrgType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public final class OrganizationDtos {
    private OrganizationDtos() {}

    public record OrganizationRequest(
            @NotNull OrgType type,
            @NotBlank @Size(max = 160) String name,
            @Size(max = 4000) String description,
            @Size(max = 80) String registrationNumber,
            @Size(max = 300) String address,
            @NotBlank @Size(max = 80) String city,
            @Size(max = 80) String state,
            @Size(max = 30) String phone,
            @Email @Size(max = 160) String email,
            @Size(max = 300) String website,
            @Size(max = 200) String openingHours,
            List<String> facilities,
            List<String> animalTypes,
            boolean emergencyServices,
            boolean homeService,
            boolean onlineConsultation,
            @Size(max = 500) String photoUrl) {}

    public record ServiceRequest(@NotBlank @Size(max = 160) String name, @NotBlank String category,
                                 @Size(max = 2000) String description, @DecimalMin("0") BigDecimal price,
                                 Integer durationMinutes) {}

    public record ServiceWithProvider(OrgService service, String providerName, String city, String phone) {}

    public record AddMemberRequest(@NotBlank @Email String email, String memberRole) {}

    public record AddDoctorRequest(@NotBlank @Email String doctorEmail) {}
}
