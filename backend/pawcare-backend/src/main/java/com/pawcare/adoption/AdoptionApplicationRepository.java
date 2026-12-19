package com.pawcare.adoption;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AdoptionApplicationRepository extends JpaRepository<AdoptionApplication, UUID> {
    List<AdoptionApplication> findByApplicantIdOrderByCreatedAtDesc(UUID applicantId);

    List<AdoptionApplication> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    boolean existsByListingIdAndApplicantId(UUID listingId, UUID applicantId);
}
