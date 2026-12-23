package com.pawcare.marketplace;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ListingRepository extends JpaRepository<Listing, UUID> {
    @Query("""
            select l from Listing l where l.status = 'APPROVED'
              and (:animalType is null or l.animalType = :animalType)
              and (:breed is null or lower(l.breed) like :breed)
              and (:city is null or lower(l.city) like :city)
              and (:q is null or lower(l.title) like :q or lower(l.description) like :q)
              and (:maxPrice is null or l.price is null or l.price <= :maxPrice)
            order by l.createdAt desc
            """)
    List<Listing> searchPublic(@Param("animalType") String animalType, @Param("breed") String breed,
                               @Param("city") String city, @Param("q") String q, @Param("maxPrice") BigDecimal maxPrice);

    List<Listing> findBySellerIdOrderByCreatedAtDesc(UUID sellerId);

    List<Listing> findByStatusOrderByCreatedAtAsc(String status);

    List<Listing> findByIdIn(Collection<UUID> ids);

    long countByStatus(String status);

    @Modifying
    @Query("update Listing l set l.status = 'EXPIRED' where l.status = 'APPROVED' and l.expiresAt < :today")
    int expireOld(@Param("today") LocalDate today);

    @Query("select distinct l.city from Listing l where l.city is not null")
    List<String> distinctCities();
}
