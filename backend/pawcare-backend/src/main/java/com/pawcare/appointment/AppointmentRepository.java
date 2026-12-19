package com.pawcare.appointment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {
    @Query("select a from Appointment a where a.doctorId = :doctorId and a.status in ('PENDING','CONFIRMED','RESCHEDULED') "
            + "and a.startTime < :to and a.endTime > :from")
    List<Appointment> findActiveOverlapping(@Param("doctorId") UUID doctorId, @Param("from") Instant from,
                                            @Param("to") Instant to);

    List<Appointment> findByOwnerIdOrderByStartTimeDesc(UUID ownerId);

    List<Appointment> findByDoctorIdOrderByStartTimeDesc(UUID doctorId);

    List<Appointment> findByHospitalIdOrderByStartTimeDesc(UUID hospitalId);

    List<Appointment> findByPetIdOrderByStartTimeDesc(UUID petId);

    boolean existsByDoctorIdAndPetId(UUID doctorId, UUID petId);

    @Query("select a from Appointment a where a.status in ('CONFIRMED','RESCHEDULED','PENDING') and a.reminderSent = false "
            + "and a.startTime between :from and :to")
    List<Appointment> findDueForReminder(@Param("from") Instant from, @Param("to") Instant to);

    long countByStatusIn(Collection<String> statuses);
}
