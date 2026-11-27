package com.trustlens.job.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analysis_results")
public class AnalysisResult {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private AnalysisJob job;

    @Column(name = "investigation_id", nullable = false, length = 36)
    private String investigationId;

    @Column(name = "result_status", nullable = false, length = 50)
    private String resultStatus; // SUCCESS, FAILED, SKIPPED, NOT_APPLICABLE, SERVICE_UNAVAILABLE

    @Column(name = "result_data_json", columnDefinition = "LONGTEXT")
    private String resultDataJson;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    @Column(name = "model_info_json", columnDefinition = "TEXT")
    private String modelInfoJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    public AnalysisResult() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public AnalysisJob getJob() { return job; }
    public void setJob(AnalysisJob job) { this.job = job; }
    public String getInvestigationId() { return investigationId; }
    public void setInvestigationId(String investigationId) { this.investigationId = investigationId; }
    public String getResultStatus() { return resultStatus; }
    public void setResultStatus(String resultStatus) { this.resultStatus = resultStatus; }
    public String getResultDataJson() { return resultDataJson; }
    public void setResultDataJson(String resultDataJson) { this.resultDataJson = resultDataJson; }
    public Double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }
    public String getModelInfoJson() { return modelInfoJson; }
    public void setModelInfoJson(String modelInfoJson) { this.modelInfoJson = modelInfoJson; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
