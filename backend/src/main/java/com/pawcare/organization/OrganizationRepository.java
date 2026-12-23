package com.pawcare.organization;

import com.pawcare.common.Enums.OrgType;
import com.pawcare.common.Enums.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
    @Query("""
            select o from Organization o
            where o.verificationStatus = com.pawcare.common.Enums.VerificationStatus.VERIFIED
              and (:type is null or o.type = :type)
              and (:city is null or lower(o.city) like :city)
              and (:q is null or lower(o.name) like :q or lower(o.description) like :q)
              and (:emergency = false or o.emergencyServices = true)
              and (:homeService = false or o.homeService = true)
            order by o.rating desc, o.name asc
            """)
    Page<Organization> searchPublic(@Param("type") OrgType type, @Param("city") String city, @Param("q") String q,
                                    @Param("emergency") boolean emergency, @Param("homeService") boolean homeService,
                                    Pageable pageable);

    List<Organization> findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus status);

    List<Organization> findByIdIn(Collection<UUID> ids);

    long countByTypeAndVerificationStatus(OrgType type, VerificationStatus status);

    @Query("select distinct o.city from Organization o where o.city is not null")
    List<String> distinctCities();
}
