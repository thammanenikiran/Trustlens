package com.trustlens.provenance.repository;

import com.trustlens.provenance.entity.ProvenanceRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProvenanceRelationshipRepository extends JpaRepository<ProvenanceRelationship, String> {
    List<ProvenanceRelationship> findByParentAssetIdOrChildAssetId(String parentAssetId, String childAssetId);
    List<ProvenanceRelationship> findByParentAssetId(String parentAssetId);
}
