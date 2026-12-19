package com.pawcare.disease.news;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DiseaseNewsRepository extends JpaRepository<DiseaseNews, UUID> {
    boolean existsByUrl(String url);

    boolean existsByTitleKey(String titleKey);

    boolean existsByDiseaseAndStateAndNotifiedTrueAndCreatedAtAfter(String disease, String state, Instant after);

    @Query("""
            select n from DiseaseNews n where n.status <> 'DISMISSED' and n.publishedAt >= :since
              and (:state is null or lower(n.state) like :state)
            order by n.publishedAt desc
            """)
    List<DiseaseNews> findPublic(@Param("state") String state, @Param("since") Instant since, Pageable page);

    List<DiseaseNews> findByStatusOrderByPublishedAtDesc(String status);

    @Modifying
    @Transactional
    @Query("delete from DiseaseNews n where n.publishedAt < :before and n.status <> 'PROMOTED'")
    int deleteOlderThan(@Param("before") Instant before);
}
