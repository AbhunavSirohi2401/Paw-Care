package com.pawcare.adoption;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AdoptionListingRepository extends JpaRepository<AdoptionListing, UUID> {
    @Query("""
            select l from AdoptionListing l where l.status in ('AVAILABLE', 'RESERVED')
              and (:kind is null or l.kind = :kind)
              and (:animalType is null or l.animalType = :animalType)
              and (:city is null or lower(l.city) like :city)
            order by case when l.status = 'AVAILABLE' then 0 else 1 end, l.createdAt desc
            """)
    List<AdoptionListing> searchPublic(@Param("kind") String kind, @Param("animalType") String animalType,
                                       @Param("city") String city);

    List<AdoptionListing> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    long countByStatus(String status);

    @Query("select distinct a.city from AdoptionListing a where a.city is not null")
    List<String> distinctCities();
}
