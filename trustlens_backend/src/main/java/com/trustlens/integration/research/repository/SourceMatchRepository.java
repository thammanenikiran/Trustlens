package com.trustlens.integration.research.repository;

import com.trustlens.integration.research.entity.SourceMatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SourceMatchRepository extends JpaRepository<SourceMatch, String> {
    List<SourceMatch> findByInvestigationIdOrderBySimilarityScoreDesc(String investigationId);
}
