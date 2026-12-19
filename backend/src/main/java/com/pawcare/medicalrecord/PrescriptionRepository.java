package com.pawcare.medicalrecord;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {
    List<Prescription> findByPetIdOrderByIssuedDateDesc(UUID petId);

    List<Prescription> findByPetIdInOrderByIssuedDateDesc(Collection<UUID> petIds);
}
