package com.pawcare.doctor;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DoctorBlockedDateRepository extends JpaRepository<DoctorBlockedDate, UUID> {
    List<DoctorBlockedDate> findByDoctorIdAndBlockedDateGreaterThanEqualOrderByBlockedDateAsc(UUID doctorId, LocalDate from);

    boolean existsByDoctorIdAndBlockedDate(UUID doctorId, LocalDate date);
}
