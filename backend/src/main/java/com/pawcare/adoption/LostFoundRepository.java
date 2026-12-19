package com.pawcare.adoption;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface LostFoundRepository extends JpaRepository<LostFoundPost, UUID> {
    @Query("""
            select p from LostFoundPost p where p.status = 'OPEN'
              and (:postType is null or p.postType = :postType)
              and (:animalType is null or p.animalType = :animalType)
              and (:city is null or lower(p.city) like :city)
            order by p.createdAt desc
            """)
    List<LostFoundPost> searchOpen(@Param("postType") String postType, @Param("animalType") String animalType,
                                   @Param("city") String city);
}
