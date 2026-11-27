package com.trustlens.asset.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "file_metadata")
public class FileMetadata {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private DigitalAsset asset;

    @Column(name = "version_id", length = 36)
    private String versionId;

    @Column(name = "raw_metadata_json", columnDefinition = "LONGTEXT")
    private String rawMetadataJson;

    @Column(name = "extracted_fields_json", columnDefinition = "LONGTEXT")
    private String extractedFieldsJson;

    @Column(name = "exif_present", nullable = false)
    private boolean exifPresent = false;

    @Column(length = 50)
    private String dimensions;

    @Column(name = "camera_make", length = 100)
    private String cameraMake;

    @Column(name = "camera_model", length = 100)
    private String cameraModel;

    @Column(length = 255)
    private String software;

    @Column(name = "creation_timestamp")
    private Instant creationTimestamp;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    public FileMetadata() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public DigitalAsset getAsset() { return asset; }
    public void setAsset(DigitalAsset asset) { this.asset = asset; }
    public String getVersionId() { return versionId; }
    public void setVersionId(String versionId) { this.versionId = versionId; }
    public String getRawMetadataJson() { return rawMetadataJson; }
    public void setRawMetadataJson(String rawMetadataJson) { this.rawMetadataJson = rawMetadataJson; }
    public String getExtractedFieldsJson() { return extractedFieldsJson; }
    public void setExtractedFieldsJson(String extractedFieldsJson) { this.extractedFieldsJson = extractedFieldsJson; }
    public boolean isExifPresent() { return exifPresent; }
    public void setExifPresent(boolean exifPresent) { this.exifPresent = exifPresent; }
    public String getDimensions() { return dimensions; }
    public void setDimensions(String dimensions) { this.dimensions = dimensions; }
    public String getCameraMake() { return cameraMake; }
    public void setCameraMake(String cameraMake) { this.cameraMake = cameraMake; }
    public String getCameraModel() { return cameraModel; }
    public void setCameraModel(String cameraModel) { this.cameraModel = cameraModel; }
    public String getSoftware() { return software; }
    public void setSoftware(String software) { this.software = software; }
    public Instant getCreationTimestamp() { return creationTimestamp; }
    public void setCreationTimestamp(Instant creationTimestamp) { this.creationTimestamp = creationTimestamp; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
