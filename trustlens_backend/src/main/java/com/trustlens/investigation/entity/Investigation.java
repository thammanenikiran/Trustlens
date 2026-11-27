package com.trustlens.investigation.entity;

import com.trustlens.asset.entity.FileType;
import com.trustlens.common.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "investigations")
public class Investigation extends BaseEntity {

    @Column(name = "owner_id", nullable = false, length = 36)
    private String ownerId;

    @Column(name = "asset_id", nullable = false, length = 36)
    private String assetId;

    @Column(nullable = false, length = 255)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_category", nullable = false, length = 50)
    private FileType contentCategory;

    @Column(name = "source_url", length = 1000)
    private String sourceUrl;

    @Column(name = "user_claim_context", columnDefinition = "TEXT")
    private String userClaimContext;

    @Column(name = "selected_methods_json", columnDefinition = "TEXT")
    private String selectedMethodsJson;

    @Column(name = "reference_asset_id", length = 36)
    private String referenceAssetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false, length = 50)
    private ProcessingStatus processingStatus = ProcessingStatus.CREATED;

    @Enumerated(EnumType.STRING)
    @Column(name = "authenticity_assessment", nullable = false, length = 50)
    private AuthenticityAssessment authenticityAssessment = AuthenticityAssessment.UNVERIFIED;

    @Column(name = "assessment_summary", columnDefinition = "TEXT")
    private String assessmentSummary;

    public Investigation() {}

    // Getters and Setters
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public FileType getContentCategory() { return contentCategory; }
    public void setContentCategory(FileType contentCategory) { this.contentCategory = contentCategory; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getUserClaimContext() { return userClaimContext; }
    public void setUserClaimContext(String userClaimContext) { this.userClaimContext = userClaimContext; }
    public String getSelectedMethodsJson() { return selectedMethodsJson; }
    public void setSelectedMethodsJson(String selectedMethodsJson) { this.selectedMethodsJson = selectedMethodsJson; }
    public String getReferenceAssetId() { return referenceAssetId; }
    public void setReferenceAssetId(String referenceAssetId) { this.referenceAssetId = referenceAssetId; }
    public ProcessingStatus getProcessingStatus() { return processingStatus; }
    public void setProcessingStatus(ProcessingStatus processingStatus) { this.processingStatus = processingStatus; }
    public AuthenticityAssessment getAuthenticityAssessment() { return authenticityAssessment; }
    public void setAuthenticityAssessment(AuthenticityAssessment authenticityAssessment) { this.authenticityAssessment = authenticityAssessment; }
    public String getAssessmentSummary() { return assessmentSummary; }
    public void setAssessmentSummary(String assessmentSummary) { this.assessmentSummary = assessmentSummary; }
}
