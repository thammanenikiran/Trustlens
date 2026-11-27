package com.trustlens.asset.service;

import com.trustlens.asset.dto.*;
import com.trustlens.asset.entity.*;
import com.trustlens.asset.event.AssetAccessedEvent;
import com.trustlens.asset.event.AssetCreatedEvent;
import com.trustlens.asset.event.AssetVersionCreatedEvent;
import com.trustlens.asset.repository.AssetVersionRepository;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.exception.AccessDeniedException;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.security.SecurityUtils;
import com.trustlens.storage.FileValidationService;
import com.trustlens.storage.MalwareScanner;
import com.trustlens.storage.StorageService;
import com.trustlens.storage.StoredFileMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

@Service
public class DigitalAssetServiceImpl implements DigitalAssetService {

    private static final Logger log = LoggerFactory.getLogger(DigitalAssetServiceImpl.class);

    private final DigitalAssetRepository assetRepository;
    private final AssetVersionRepository versionRepository;
    private final StorageService storageService;
    private final FileValidationService validationService;
    private final MalwareScanner malwareScanner;
    private final ApplicationEventPublisher eventPublisher;

    public DigitalAssetServiceImpl(
            DigitalAssetRepository assetRepository,
            AssetVersionRepository versionRepository,
            StorageService storageService,
            FileValidationService validationService,
            MalwareScanner malwareScanner,
            ApplicationEventPublisher eventPublisher) {
        this.assetRepository = assetRepository;
        this.versionRepository = versionRepository;
        this.storageService = storageService;
        this.validationService = validationService;
        this.malwareScanner = malwareScanner;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public DigitalAssetResponse uploadAsset(MultipartFile file, AssetVisibility visibility, String organizationId) {
        String currentUserId = SecurityUtils.getCurrentUserId();

        // 1. Validate file format and inspect signature
        FileValidationService.ValidatedFile validated = validationService.validate(file);

        // 2. Stream to private storage and compute SHA-256
        StoredFileMetadata stored;
        try (InputStream is = file.getInputStream()) {
            stored = storageService.store(is, validated.sanitizedFilename(), validated.detectedMimeType(), validated.size());
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload file to storage: " + e.getMessage(), e);
        }

        // 3. Perform security scanning
        byte[] headerBytes = new byte[32];
        try (InputStream checkStream = storageService.retrieve(stored.storageKey())) {
            checkStream.read(headerBytes);
        } catch (Exception ignored) {}
        MalwareScanner.ScanResult scanResult = malwareScanner.scan(stored.storageKey(), headerBytes);

        SecurityScanStatus scanStatus = (scanResult.status() == MalwareScanner.Status.QUARANTINED)
                ? SecurityScanStatus.QUARANTINED
                : SecurityScanStatus.PASSED;

        // 4. Persist digital asset entity
        DigitalAsset asset = new DigitalAsset();
        asset.setOwnerId(currentUserId);
        asset.setOrganizationId(organizationId);
        asset.setOriginalFilename(validated.sanitizedFilename());
        asset.setStorageKey(stored.storageKey());
        asset.setFileType(validated.fileType());
        asset.setMimeType(validated.detectedMimeType());
        asset.setFileSize(stored.size());
        asset.setSha256Hash(stored.sha256Hash());
        asset.setVisibility(visibility != null ? visibility : AssetVisibility.PRIVATE);
        asset.setSecurityScanStatus(scanStatus);
        asset.setCurrentVersionNumber(1);
        asset.setStatus(AssetStatus.ACTIVE);

        asset = assetRepository.save(asset);

        // 5. Create initial version record
        AssetVersion initialVersion = new AssetVersion();
        initialVersion.setAsset(asset);
        initialVersion.setVersionNumber(1);
        initialVersion.setParentVersionId(null);
        initialVersion.setStorageKey(stored.storageKey());
        initialVersion.setOriginalFilename(validated.sanitizedFilename());
        initialVersion.setFileSize(stored.size());
        initialVersion.setSha256Hash(stored.sha256Hash());
        initialVersion.setMimeType(validated.detectedMimeType());
        initialVersion.setChangeSummary("Initial asset registration");
        initialVersion.setCreatedBy(currentUserId);

        initialVersion = versionRepository.save(initialVersion);

        // 6. Emit asset creation domain event for provenance engine & audit logging
        eventPublisher.publishEvent(new AssetCreatedEvent(
                asset.getId(),
                initialVersion.getId(),
                currentUserId,
                asset.getOriginalFilename(),
                asset.getSha256Hash(),
                asset.getMimeType(),
                asset.getFileSize()
        ));

        log.info("Asset [{}] registered successfully with SHA-256: {}", asset.getId(), asset.getSha256Hash());
        return DigitalAssetResponse.from(asset);
    }

    @Override
    @Transactional(readOnly = true)
    public DigitalAssetResponse getAssetById(String assetId) {
        DigitalAsset asset = findAndVerifyAccess(assetId);
        return DigitalAssetResponse.from(asset);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadAssetFile(String assetId) {
        DigitalAsset asset = findAndVerifyAccess(assetId);
        if (asset.getSecurityScanStatus() == SecurityScanStatus.QUARANTINED) {
            throw new AccessDeniedException("This asset has been quarantined for security reasons and cannot be downloaded.");
        }

        String currentUserId = SecurityUtils.getCurrentUserId();
        eventPublisher.publishEvent(new AssetAccessedEvent(assetId, currentUserId, "DOWNLOAD", null));

        return storageService.retrieveAsResource(asset.getStorageKey());
    }

    @Override
    @Transactional
    public DigitalAssetResponse createNewVersion(String assetId, MultipartFile file, String changeSummary) {
        DigitalAsset asset = findAndVerifyAccess(assetId);
        String currentUserId = SecurityUtils.getCurrentUserId();

        FileValidationService.ValidatedFile validated = validationService.validate(file);

        StoredFileMetadata stored;
        try (InputStream is = file.getInputStream()) {
            stored = storageService.store(is, validated.sanitizedFilename(), validated.detectedMimeType(), validated.size());
        } catch (Exception e) {
            throw new RuntimeException("Failed to store new version file: " + e.getMessage(), e);
        }

        int nextVersionNumber = asset.getCurrentVersionNumber() + 1;
        AssetVersion latestVersion = versionRepository.findByAssetIdAndVersionNumber(assetId, asset.getCurrentVersionNumber())
                .orElse(null);
        String parentVersionId = (latestVersion != null) ? latestVersion.getId() : null;

        AssetVersion newVersion = new AssetVersion();
        newVersion.setAsset(asset);
        newVersion.setVersionNumber(nextVersionNumber);
        newVersion.setParentVersionId(parentVersionId);
        newVersion.setStorageKey(stored.storageKey());
        newVersion.setOriginalFilename(validated.sanitizedFilename());
        newVersion.setFileSize(stored.size());
        newVersion.setSha256Hash(stored.sha256Hash());
        newVersion.setMimeType(validated.detectedMimeType());
        newVersion.setChangeSummary(changeSummary != null ? changeSummary : "Version update " + nextVersionNumber);
        newVersion.setCreatedBy(currentUserId);

        newVersion = versionRepository.save(newVersion);

        // Update asset reference to latest version
        asset.setCurrentVersionNumber(nextVersionNumber);
        asset.setStorageKey(stored.storageKey());
        asset.setFileSize(stored.size());
        asset.setSha256Hash(stored.sha256Hash());
        asset.setOriginalFilename(validated.sanitizedFilename());
        asset.setMimeType(validated.detectedMimeType());
        asset = assetRepository.save(asset);

        eventPublisher.publishEvent(new AssetVersionCreatedEvent(
                asset.getId(),
                newVersion.getId(),
                parentVersionId,
                nextVersionNumber,
                currentUserId,
                stored.sha256Hash(),
                newVersion.getChangeSummary()
        ));

        return DigitalAssetResponse.from(asset);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssetVersionResponse> getAssetVersions(String assetId) {
        findAndVerifyAccess(assetId);
        return versionRepository.findByAssetIdOrderByVersionNumberDesc(assetId).stream()
                .map(AssetVersionResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DigitalAssetResponse> listMyAssets(Pageable pageable) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        return assetRepository.findByOwnerIdAndStatusNot(currentUserId, AssetStatus.DELETED, pageable)
                .map(DigitalAssetResponse::from);
    }

    @Override
    @Transactional
    public DigitalAssetResponse updateAsset(String assetId, UpdateAssetRequest request) {
        DigitalAsset asset = findAndVerifyAccess(assetId);
        if (request.visibility() != null) {
            asset.setVisibility(request.visibility());
        }
        asset = assetRepository.save(asset);
        return DigitalAssetResponse.from(asset);
    }

    @Override
    @Transactional
    public void archiveAsset(String assetId) {
        DigitalAsset asset = findAndVerifyAccess(assetId);
        asset.setStatus(AssetStatus.ARCHIVED);
        assetRepository.save(asset);
    }

    @Override
    @Transactional
    public void deleteAsset(String assetId) {
        DigitalAsset asset = findAndVerifyAccess(assetId);
        asset.setStatus(AssetStatus.DELETED);
        assetRepository.save(asset);
    }

    private DigitalAsset findAndVerifyAccess(String assetId) {
        DigitalAsset asset = assetRepository.findByIdAndStatusNot(assetId, AssetStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", assetId));

        String currentUserId = SecurityUtils.getCurrentUserId();
        boolean isOwner = asset.getOwnerId().equals(currentUserId);
        boolean isAdmin = SecurityUtils.isAdmin();
        boolean isPublic = asset.getVisibility() == AssetVisibility.PUBLIC;

        if (!isOwner && !isAdmin && !isPublic) {
            throw new AccessDeniedException("Access denied: You do not own or have permission to access asset " + assetId);
        }
        return asset;
    }
}
