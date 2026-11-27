package com.trustlens.asset.service;

import com.trustlens.asset.dto.*;
import com.trustlens.asset.entity.AssetVisibility;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DigitalAssetService {
    DigitalAssetResponse uploadAsset(MultipartFile file, AssetVisibility visibility, String organizationId);
    DigitalAssetResponse getAssetById(String assetId);
    Resource downloadAssetFile(String assetId);
    DigitalAssetResponse createNewVersion(String assetId, MultipartFile file, String changeSummary);
    List<AssetVersionResponse> getAssetVersions(String assetId);
    Page<DigitalAssetResponse> listMyAssets(Pageable pageable);
    DigitalAssetResponse updateAsset(String assetId, UpdateAssetRequest request);
    void archiveAsset(String assetId);
    void deleteAsset(String assetId);
}
