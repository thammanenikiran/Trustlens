package com.trustlens.provenance.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "provenance_relationships")
public class ProvenanceRelationship {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "parent_asset_id", nullable = false, length = 36)
    private String parentAssetId;

    @Column(name = "child_asset_id", nullable = false, length = 36)
    private String childAssetId;

    @Column(name = "relationship_type", nullable = false, length = 50)
    private String relationshipType; // DERIVED_FROM, DUPLICATE_OF, CONVERTED_FROM, COMPONENT_OF

    @Column(name = "confidence_notes", length = 500)
    private String confidenceNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    public ProvenanceRelationship() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getParentAssetId() { return parentAssetId; }
    public void setParentAssetId(String parentAssetId) { this.parentAssetId = parentAssetId; }
    public String getChildAssetId() { return childAssetId; }
    public void setChildAssetId(String childAssetId) { this.childAssetId = childAssetId; }
    public String getRelationshipType() { return relationshipType; }
    public void setRelationshipType(String relationshipType) { this.relationshipType = relationshipType; }
    public String getConfidenceNotes() { return confidenceNotes; }
    public void setConfidenceNotes(String confidenceNotes) { this.confidenceNotes = confidenceNotes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
