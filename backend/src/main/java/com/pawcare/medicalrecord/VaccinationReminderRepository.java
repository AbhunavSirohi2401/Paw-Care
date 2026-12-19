package com.pawcare.medicalrecord;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface VaccinationReminderRepository extends JpaRepository<VaccinationReminder, UUID> {
    List<VaccinationReminder> findByPetIdOrderByDueDateAsc(UUID petId);

    List<VaccinationReminder> findByPetIdInAndStatusOrderByDueDateAsc(Collection<UUID> petIds, String status);

    List<VaccinationReminder> findByStatusAndNotifiedFalseAndDueDateLessThanEqual(String status, LocalDate date);
}
