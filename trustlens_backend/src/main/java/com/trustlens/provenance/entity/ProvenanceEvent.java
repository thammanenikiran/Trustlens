package com.trustlens.provenance.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "provenance_events")
public class ProvenanceEvent {

    public static final String GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000";

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "asset_id", nullable = false, length = 36)
    private String assetId;

    @Column(name = "version_id", length = 36)
    private String versionId;

    @Column(name = "actor_id", length = 36)
    private String actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 50)
    private ProvenanceEventType eventType;

    @Column(name = "sequence_number", nullable = false)
    private long sequenceNumber;

    @Column(name = "source_info", nullable = false, length = 255)
    private String sourceInfo;

    @Column(name = "input_hash", length = 64)
    private String inputHash;

    @Column(name = "output_hash", length = 64)
    private String outputHash;

    @Column(name = "previous_event_hash", nullable = false, length = 64)
    private String previousEventHash;

    @Column(name = "current_event_hash", nullable = false, length = 64)
    private String currentEventHash;

    @Column(name = "supporting_evidence_ref", length = 255)
    private String supportingEvidenceRef;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    public ProvenanceEvent() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public String getVersionId() { return versionId; }
    public void setVersionId(String versionId) { this.versionId = versionId; }
    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }
    public ProvenanceEventType getEventType() { return eventType; }
    public void setEventType(ProvenanceEventType eventType) { this.eventType = eventType; }
    public long getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(long sequenceNumber) { this.sequenceNumber = sequenceNumber; }
    public String getSourceInfo() { return sourceInfo; }
    public void setSourceInfo(String sourceInfo) { this.sourceInfo = sourceInfo; }
    public String getInputHash() { return inputHash; }
    public void setInputHash(String inputHash) { this.inputHash = inputHash; }
    public String getOutputHash() { return outputHash; }
    public void setOutputHash(String outputHash) { this.outputHash = outputHash; }
    public String getPreviousEventHash() { return previousEventHash; }
    public void setPreviousEventHash(String previousEventHash) { this.previousEventHash = previousEventHash; }
    public String getCurrentEventHash() { return currentEventHash; }
    public void setCurrentEventHash(String currentEventHash) { this.currentEventHash = currentEventHash; }
    public String getSupportingEvidenceRef() { return supportingEvidenceRef; }
    public void setSupportingEvidenceRef(String supportingEvidenceRef) { this.supportingEvidenceRef = supportingEvidenceRef; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
