package com.pawcare.pharmacy;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface MedicineRepository extends JpaRepository<Medicine, UUID> {
    @Query("""
            select m from Medicine m, Organization o
            where m.pharmacyId = o.id
              and o.verificationStatus = com.pawcare.common.Enums.VerificationStatus.VERIFIED
              and (m.expiryDate is null or m.expiryDate >= :today)
              and (:pharmacyId is null or m.pharmacyId = :pharmacyId)
              and (:category is null or m.category = :category)
              and (:q is null or lower(m.name) like :q or lower(m.description) like :q or lower(m.manufacturer) like :q)
            order by m.name
            """)
    List<Medicine> searchPublic(@Param("pharmacyId") UUID pharmacyId, @Param("category") String category,
                                @Param("q") String q, @Param("today") LocalDate today);

    List<Medicine> findByPharmacyIdOrderByNameAsc(UUID pharmacyId);
}
