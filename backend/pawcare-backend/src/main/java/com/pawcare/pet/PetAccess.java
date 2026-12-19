package com.pawcare.pet;

import com.pawcare.appointment.AppointmentRepository;
import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.doctor.Doctor;
import com.pawcare.doctor.DoctorRepository;
import com.pawcare.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Medical-record access rules: the owner always; a doctor only when they have a care relationship
 * (an appointment) with the pet; administrators with audit logging.
 */
@Component
@RequiredArgsConstructor
public class PetAccess {
    private final PetRepository pets;
    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final AuthContext auth;
    private final AuditService audit;

    public Pet requireOwner(UUID petId) {
        Pet pet = pets.findById(petId).orElseThrow(() -> ApiException.notFound("Pet"));
        if (!pet.getOwnerId().equals(auth.userId())) throw ApiException.notFound("Pet");
        return pet;
    }

    /** Returns the pet if the caller may read its health records. Non-owner access is audited. */
    public Pet requireRead(UUID petId) {
        Pet pet = pets.findById(petId).orElseThrow(() -> ApiException.notFound("Pet"));
        UUID uid = auth.userId();
        if (pet.getOwnerId().equals(uid)) return pet;
        Optional<Doctor> doctor = careDoctor(pet);
        if (doctor.isPresent()) {
            audit.log("MEDICAL_RECORD_ACCESS", "Pet", petId, "doctor=" + doctor.get().getId());
            return pet;
        }
        if (auth.isAdmin()) {
            audit.log("MEDICAL_RECORD_ACCESS", "Pet", petId, "admin access");
            return pet;
        }
        throw ApiException.notFound("Pet");
    }

    /** The caller's doctor profile, if it is verified and has an appointment with this pet. */
    public Optional<Doctor> careDoctor(Pet pet) {
        return auth.userIdIfPresent().flatMap(doctors::findByUserId)
                .filter(d -> d.getVerificationStatus() == com.pawcare.common.Enums.VerificationStatus.VERIFIED)
                .filter(d -> appointments.existsByDoctorIdAndPetId(d.getId(), pet.getId()));
    }
}
