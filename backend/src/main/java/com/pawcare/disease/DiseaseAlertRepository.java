package com.pawcare.disease;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DiseaseAlertRepository extends JpaRepository<DiseaseAlert, UUID> {
    @Query("""
            select a from DiseaseAlert a where a.published = true
              and (:active = false or a.status <> 'RESOLVED')
              and (:historical = false or a.status = 'RESOLVED')
              and (:state is null or lower(a.state) like :state)
            order by case a.severity when 'HIGH' then 0 when 'MEDIUM' then 1 else 2 end, a.updatedAt desc
            """)
    List<DiseaseAlert> findPublic(@Param("active") boolean active, @Param("historical") boolean historical,
                                  @Param("state") String state);

    List<DiseaseAlert> findAllByOrderByUpdatedAtDesc();

    long countByPublishedTrueAndStatusNot(String status);
}
