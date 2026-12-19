package com.pawcare.disease;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DiseaseReportRepository extends JpaRepository<DiseaseReport, UUID> {
    List<DiseaseReport> findByReporterIdOrderByCreatedAtDesc(UUID reporterId);

    List<DiseaseReport> findByStatusInOrderByCreatedAtDesc(Collection<String> statuses);

    List<DiseaseReport> findAllByOrderByCreatedAtDesc();

    long countByStatusIn(Collection<String> statuses);
}
