package com.pawcare.marketplace;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ListingFavoriteRepository extends JpaRepository<ListingFavorite, UUID> {
    Optional<ListingFavorite> findByListingIdAndUserId(UUID listingId, UUID userId);

    List<ListingFavorite> findByUserId(UUID userId);
}
