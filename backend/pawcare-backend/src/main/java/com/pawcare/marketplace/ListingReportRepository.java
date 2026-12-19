package com.pawcare.marketplace;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ListingReportRepository extends JpaRepository<ListingReport, UUID> {
    boolean existsByListingIdAndReporterId(UUID listingId, UUID reporterId);

    List<ListingReport> findByListingIdOrderByCreatedAtDesc(UUID listingId);
}
