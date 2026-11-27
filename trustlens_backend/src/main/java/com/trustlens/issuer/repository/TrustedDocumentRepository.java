package com.trustlens.issuer.repository;

import com.trustlens.issuer.entity.DocumentCategory;
import com.trustlens.issuer.entity.TrustedDocument;
import com.trustlens.issuer.entity.TrustedDocumentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TrustedDocumentRepository extends JpaRepository<TrustedDocument, String> {
    Optional<TrustedDocument> findByOrganizationIdAndDocumentIdentifier(String organizationId, String documentIdentifier);
    Optional<TrustedDocument> findBySha256HashAndStatus(String sha256Hash, TrustedDocumentStatus status);
    Page<TrustedDocument> findByOrganizationId(String organizationId, Pageable pageable);
    Page<TrustedDocument> findByDocumentCategory(DocumentCategory category, Pageable pageable);
    long countByStatus(TrustedDocumentStatus status);
}
