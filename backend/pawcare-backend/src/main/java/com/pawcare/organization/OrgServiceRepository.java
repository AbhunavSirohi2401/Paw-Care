package com.pawcare.organization;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OrgServiceRepository extends JpaRepository<OrgService, UUID> {
    List<OrgService> findByOrganizationIdOrderByNameAsc(UUID organizationId);

    @Query("""
            select s from OrgService s, Organization o
            where s.organizationId = o.id
              and o.verificationStatus = com.pawcare.common.Enums.VerificationStatus.VERIFIED
              and o.type = com.pawcare.common.Enums.OrgType.SERVICE_PROVIDER
              and (:category is null or s.category = :category)
              and (:city is null or lower(o.city) like :city)
            order by s.name
            """)
    List<OrgService> searchProviderServices(@Param("category") String category, @Param("city") String city);
}
