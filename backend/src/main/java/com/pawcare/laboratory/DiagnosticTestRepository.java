package com.pawcare.laboratory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DiagnosticTestRepository extends JpaRepository<DiagnosticTest, UUID> {
    List<DiagnosticTest> findByLaboratoryIdOrderByCategoryAscNameAsc(UUID laboratoryId);
}
