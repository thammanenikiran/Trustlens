package com.trustlens.asset.repository;

import com.trustlens.asset.entity.AssetStatus;
import com.trustlens.asset.entity.DigitalAsset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DigitalAssetRepository extends JpaRepository<DigitalAsset, String> {

    Optional<DigitalAsset> findByIdAndStatusNot(String id, AssetStatus status);

    Page<DigitalAsset> findByOwnerIdAndStatusNot(String ownerId, AssetStatus status, Pageable pageable);

    @Query("SELECT a FROM DigitalAsset a WHERE a.ownerId = :ownerId AND a.sha256Hash = :hash AND a.status != 'DELETED'")
    Optional<DigitalAsset> findByOwnerIdAndSha256Hash(@Param("ownerId") String ownerId, @Param("hash") String hash);

    Optional<DigitalAsset> findBySha256Hash(String sha256Hash);

    long countByStatus(AssetStatus status);

    @Query("SELECT SUM(a.fileSize) FROM DigitalAsset a WHERE a.status != 'DELETED'")
    Long getTotalStorageBytes();
}
