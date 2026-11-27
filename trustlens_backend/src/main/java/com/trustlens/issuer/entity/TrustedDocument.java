package com.trustlens.issuer.entity;

import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.common.BaseEntity;
import com.trustlens.organization.entity.Organization;
import com.trustlens.user.entity.User;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.Instant;

@Entity
@Table(name = "trusted_documents")
public class TrustedDocument extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "document_identifier", nullable = false, length = 100)
    private String documentIdentifier;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_category", nullable = false, length = 50)
    private DocumentCategory documentCategory;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issuer_id", nullable = false)
    private User issuer;

    @Column(name = "recipient_reference", nullable = false, length = 255)
    private String recipientReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private DigitalAsset asset;

    @Column(name = "sha256_hash", nullable = false, length = 64)
    private String sha256Hash;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "document_version", nullable = false)
    private int documentVersion = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private TrustedDocumentStatus status = TrustedDocumentStatus.ACTIVE;

    @Column(name = "revocation_reason", columnDefinition = "TEXT")
    private String revocationReason;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    public TrustedDocument() {}

    // Getters and Setters
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization organization) { this.organization = organization; }
    public String getDocumentIdentifier() { return documentIdentifier; }
    public void setDocumentIdentifier(String documentIdentifier) { this.documentIdentifier = documentIdentifier; }
    public DocumentCategory getDocumentCategory() { return documentCategory; }
    public void setDocumentCategory(DocumentCategory documentCategory) { this.documentCategory = documentCategory; }
    public User getIssuer() { return issuer; }
    public void setIssuer(User issuer) { this.issuer = issuer; }
    public String getRecipientReference() { return recipientReference; }
    public void setRecipientReference(String recipientReference) { this.recipientReference = recipientReference; }
    public DigitalAsset getAsset() { return asset; }
    public void setAsset(DigitalAsset asset) { this.asset = asset; }
    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }
    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public int getDocumentVersion() { return documentVersion; }
    public void setDocumentVersion(int documentVersion) { this.documentVersion = documentVersion; }
    public TrustedDocumentStatus getStatus() { return status; }
    public void setStatus(TrustedDocumentStatus status) { this.status = status; }
    public String getRevocationReason() { return revocationReason; }
    public void setRevocationReason(String revocationReason) { this.revocationReason = revocationReason; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
}
