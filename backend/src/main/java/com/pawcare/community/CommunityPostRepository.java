package com.pawcare.community;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CommunityPostRepository extends JpaRepository<CommunityPost, UUID> {
    List<CommunityPost> findByCommunityIdAndHiddenFalseOrderByCreatedAtDesc(UUID communityId, Pageable pageable);

    List<CommunityPost> findByCommunityIdInAndHiddenFalseOrderByCreatedAtDesc(Collection<UUID> ids, Pageable pageable);

    List<CommunityPost> findByReportCountGreaterThanOrderByReportCountDesc(int count);
}
