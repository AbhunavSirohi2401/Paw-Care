package com.pawcare.community;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CommunityRepository extends JpaRepository<Community, UUID> {
    @Query("select c from Community c where (:q is null or lower(c.name) like :q or lower(c.description) like :q) "
            + "order by c.memberCount desc, c.name")
    List<Community> search(@Param("q") String q);

    boolean existsByNameIgnoreCase(String name);
}
