package com.pawcare.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findTop50ByTargetTypeAndTargetIdOrderByCreatedAtDesc(String targetType, UUID targetId);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.targetType = :type and r.targetId = :id")
    double averageFor(@Param("type") String type, @Param("id") UUID id);

    long countByTargetTypeAndTargetId(String targetType, UUID targetId);
}
