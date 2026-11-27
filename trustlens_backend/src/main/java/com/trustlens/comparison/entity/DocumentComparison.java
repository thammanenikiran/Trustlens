package com.trustlens.comparison.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_comparisons")
public class DocumentComparison {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "investigation_id", nullable = false, length = 36)
    private String investigationId;

    @Column(name = "submitted_asset_id", nullable = false, length = 36)
    private String submittedAssetId;

    @Column(name = "reference_asset_id", length = 36)
    private String referenceAssetId;

    @Column(name = "trusted_document_id", length = 36)
    private String trustedDocumentId;

    @Column(name = "hash_match", nullable = false)
    private boolean hashMatch = false;

    @Column(name = "added_text_json", columnDefinition = "LONGTEXT")
    private String addedTextJson;

    @Column(name = "removed_text_json", columnDefinition = "LONGTEXT")
    private String removedTextJson;

    @Column(name = "modified_text_json", columnDefinition = "LONGTEXT")
    private String modifiedTextJson;

    @Column(name = "metadata_diff_json", columnDefinition = "LONGTEXT")
    private String metadataDiffJson;

    @Column(name = "comparison_summary", columnDefinition = "TEXT")
    private String comparisonSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    public DocumentComparison() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getInvestigationId() { return investigationId; }
    public void setInvestigationId(String investigationId) { this.investigationId = investigationId; }
    public String getSubmittedAssetId() { return submittedAssetId; }
    public void setSubmittedAssetId(String submittedAssetId) { this.submittedAssetId = submittedAssetId; }
    public String getReferenceAssetId() { return referenceAssetId; }
    public void setReferenceAssetId(String referenceAssetId) { this.referenceAssetId = referenceAssetId; }
    public String getTrustedDocumentId() { return trustedDocumentId; }
    public void setTrustedDocumentId(String trustedDocumentId) { this.trustedDocumentId = trustedDocumentId; }
    public boolean isHashMatch() { return hashMatch; }
    public void setHashMatch(boolean hashMatch) { this.hashMatch = hashMatch; }
    public String getAddedTextJson() { return addedTextJson; }
    public void setAddedTextJson(String addedTextJson) { this.addedTextJson = addedTextJson; }
    public String getRemovedTextJson() { return removedTextJson; }
    public void setRemovedTextJson(String removedTextJson) { this.removedTextJson = removedTextJson; }
    public String getModifiedTextJson() { return modifiedTextJson; }
    public void setModifiedTextJson(String modifiedTextJson) { this.modifiedTextJson = modifiedTextJson; }
    public String getMetadataDiffJson() { return metadataDiffJson; }
    public void setMetadataDiffJson(String metadataDiffJson) { this.metadataDiffJson = metadataDiffJson; }
    public String getComparisonSummary() { return comparisonSummary; }
    public void setComparisonSummary(String comparisonSummary) { this.comparisonSummary = comparisonSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
