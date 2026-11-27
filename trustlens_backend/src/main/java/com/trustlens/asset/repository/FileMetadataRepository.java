package com.trustlens.asset.repository;

import com.trustlens.asset.entity.FileMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FileMetadataRepository extends JpaRepository<FileMetadata, String> {
    Optional<FileMetadata> findByAssetId(String assetId);
    Optional<FileMetadata> findByVersionId(String versionId);
}
