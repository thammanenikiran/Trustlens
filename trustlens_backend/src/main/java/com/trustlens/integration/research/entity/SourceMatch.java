package com.trustlens.integration.research.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "source_matches")
public class SourceMatch {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "investigation_id", nullable = false, length = 36)
    private String investigationId;

    @Column(name = "asset_id", nullable = false, length = 36)
    private String assetId;

    @Column(name = "source_url", nullable = false, length = 1000)
    private String sourceUrl;

    @Column(length = 255)
    private String title;

    @Column(length = 255)
    private String publisher;

    @Column(name = "publication_date")
    private LocalDate publicationDate;

    @Column(name = "similarity_score")
    private Double similarityScore;

    @Column(name = "source_trust_level", nullable = false, length = 50)
    private String sourceTrustLevel = "UNKNOWN";

    @Column(name = "match_context", columnDefinition = "TEXT")
    private String matchContext;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    public SourceMatch() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getInvestigationId() { return investigationId; }
    public void setInvestigationId(String investigationId) { this.investigationId = investigationId; }
    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public LocalDate getPublicationDate() { return publicationDate; }
    public void setPublicationDate(LocalDate publicationDate) { this.publicationDate = publicationDate; }
    public Double getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(Double similarityScore) { this.similarityScore = similarityScore; }
    public String getSourceTrustLevel() { return sourceTrustLevel; }
    public void setSourceTrustLevel(String sourceTrustLevel) { this.sourceTrustLevel = sourceTrustLevel; }
    public String getMatchContext() { return matchContext; }
    public void setMatchContext(String matchContext) { this.matchContext = matchContext; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
