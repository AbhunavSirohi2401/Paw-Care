package com.pawcare.doctor;

import com.pawcare.common.Enums.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorRepository extends JpaRepository<Doctor, UUID> {
    Optional<Doctor> findByUserId(UUID userId);

    Optional<Doctor> findByEmailIgnoreCase(String email);

    @Query("""
            select d from Doctor d
            where d.verificationStatus = com.pawcare.common.Enums.VerificationStatus.VERIFIED
              and (:city is null or lower(d.city) like :city)
              and (:specialization is null or lower(d.specialization) like :specialization)
              and (:q is null or lower(d.fullName) like :q or lower(d.specialization) like :q or lower(d.bio) like :q)
              and (:hospitalId is null or d.hospitalId = :hospitalId)
            order by d.rating desc, d.experienceYears desc
            """)
    Page<Doctor> searchPublic(@Param("city") String city, @Param("specialization") String specialization,
                              @Param("q") String q, @Param("hospitalId") UUID hospitalId, Pageable pageable);

    List<Doctor> findByHospitalIdAndVerificationStatus(UUID hospitalId, VerificationStatus status);

    List<Doctor> findByHospitalId(UUID hospitalId);

    List<Doctor> findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus status);

    long countByVerificationStatus(VerificationStatus status);

    @Query("select distinct d.city from Doctor d where d.city is not null")
    List<String> distinctCities();
}
