package com.trustlens.provenance.repository;

import com.trustlens.provenance.entity.ProvenanceEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProvenanceEventRepository extends JpaRepository<ProvenanceEvent, String> {
    List<ProvenanceEvent> findByAssetIdOrderBySequenceNumberAsc(String assetId);
    Optional<ProvenanceEvent> findTopByAssetIdOrderBySequenceNumberDesc(String assetId);
    long countByAssetId(String assetId);
}
