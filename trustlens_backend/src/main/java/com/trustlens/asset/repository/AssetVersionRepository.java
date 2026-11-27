package com.trustlens.asset.repository;

import com.trustlens.asset.entity.AssetVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssetVersionRepository extends JpaRepository<AssetVersion, String> {
    List<AssetVersion> findByAssetIdOrderByVersionNumberDesc(String assetId);
    Optional<AssetVersion> findByAssetIdAndVersionNumber(String assetId, int versionNumber);
}
