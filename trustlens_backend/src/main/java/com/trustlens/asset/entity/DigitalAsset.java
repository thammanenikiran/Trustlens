package com.trustlens.asset.entity;

import com.trustlens.common.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "digital_assets")
public class DigitalAsset extends BaseEntity {

    @Column(name = "owner_id", nullable = false, length = 36)
    private String ownerId;

    @Column(name = "organization_id", length = 36)
    private String organizationId;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "storage_key", nullable = false, length = 500)
    private String storageKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false, length = 50)
    private FileType fileType;

    @Column(name = "mime_type", nullable = false, length = 100)
    private String mimeType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "sha256_hash", nullable = false, length = 64)
    private String sha256Hash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private AssetVisibility visibility = AssetVisibility.PRIVATE;

    @Enumerated(EnumType.STRING)
    @Column(name = "security_scan_status", nullable = false, length = 50)
    private SecurityScanStatus securityScanStatus = SecurityScanStatus.PASSED;

    @Column(name = "current_version_number", nullable = false)
    private int currentVersionNumber = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private AssetStatus status = AssetStatus.ACTIVE;

    public DigitalAsset() {}

    // Getters and Setters
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public String getOrganizationId() { return organizationId; }
    public void setOrganizationId(String organizationId) { this.organizationId = organizationId; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public FileType getFileType() { return fileType; }
    public void setFileType(FileType fileType) { this.fileType = fileType; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }
    public AssetVisibility getVisibility() { return visibility; }
    public void setVisibility(AssetVisibility visibility) { this.visibility = visibility; }
    public SecurityScanStatus getSecurityScanStatus() { return securityScanStatus; }
    public void setSecurityScanStatus(SecurityScanStatus securityScanStatus) { this.securityScanStatus = securityScanStatus; }
    public int getCurrentVersionNumber() { return currentVersionNumber; }
    public void setCurrentVersionNumber(int currentVersionNumber) { this.currentVersionNumber = currentVersionNumber; }
    public AssetStatus getStatus() { return status; }
    public void setStatus(AssetStatus status) { this.status = status; }
}
