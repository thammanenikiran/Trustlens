package com.trustlens.comparison.repository;

import com.trustlens.comparison.entity.DocumentComparison;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentComparisonRepository extends JpaRepository<DocumentComparison, String> {
    List<DocumentComparison> findByInvestigationId(String investigationId);
    Optional<DocumentComparison> findTopByInvestigationIdOrderByCreatedAtDesc(String investigationId);
}
