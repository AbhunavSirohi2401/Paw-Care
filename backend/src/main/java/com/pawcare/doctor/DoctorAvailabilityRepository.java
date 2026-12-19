package com.pawcare.doctor;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, UUID> {
    List<DoctorAvailability> findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(UUID doctorId);

    List<DoctorAvailability> findByDoctorIdAndDayOfWeek(UUID doctorId, String dayOfWeek);

    void deleteByDoctorId(UUID doctorId);
}
