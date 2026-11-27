package com.trustlens.evidence.repository;

import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvidenceItemRepository extends JpaRepository<EvidenceItem, String> {
    List<EvidenceItem> findByInvestigationIdOrderByCreatedAtAsc(String investigationId);
    List<EvidenceItem> findByInvestigationIdAndCategory(String investigationId, EvidenceCategory category);
}
