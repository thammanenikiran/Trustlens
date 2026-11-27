package com.trustlens.evidence.entity;

import com.trustlens.investigation.entity.Investigation;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "evidence_items")
public class EvidenceItem {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "investigation_id", nullable = false)
    private Investigation investigation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private EvidenceCategory category;

    @Column(nullable = false, length = 255)
    private String source;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String finding;

    @Column(name = "verification_status", nullable = false, length = 50)
    private String verificationStatus; // VERIFIED, UNVERIFIED, CONFLICT, FAILED

    @Column(name = "supporting_details_json", columnDefinition = "LONGTEXT")
    private String supportingDetailsJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_trust_level", nullable = false, length = 50)
    private ReferenceTrustLevel referenceTrustLevel = ReferenceTrustLevel.UNKNOWN;

    @Column(columnDefinition = "TEXT")
    private String limitations;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    public EvidenceItem() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Investigation getInvestigation() { return investigation; }
    public void setInvestigation(Investigation investigation) { this.investigation = investigation; }
    public EvidenceCategory getCategory() { return category; }
    public void setCategory(EvidenceCategory category) { this.category = category; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getFinding() { return finding; }
    public void setFinding(String finding) { this.finding = finding; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getSupportingDetailsJson() { return supportingDetailsJson; }
    public void setSupportingDetailsJson(String supportingDetailsJson) { this.supportingDetailsJson = supportingDetailsJson; }
    public ReferenceTrustLevel getReferenceTrustLevel() { return referenceTrustLevel; }
    public void setReferenceTrustLevel(ReferenceTrustLevel referenceTrustLevel) { this.referenceTrustLevel = referenceTrustLevel; }
    public String getLimitations() { return limitations; }
    public void setLimitations(String limitations) { this.limitations = limitations; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
