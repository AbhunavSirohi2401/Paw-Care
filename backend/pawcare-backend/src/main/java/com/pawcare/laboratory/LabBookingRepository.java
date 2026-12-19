package com.pawcare.laboratory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LabBookingRepository extends JpaRepository<LabBooking, UUID> {
    List<LabBooking> findByOwnerIdOrderByScheduledAtDesc(UUID ownerId);

    List<LabBooking> findByLaboratoryIdOrderByScheduledAtDesc(UUID laboratoryId);

    List<LabBooking> findByPetIdOrderByScheduledAtDesc(UUID petId);
}
