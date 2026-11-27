package com.trustlens.issuer.service;

import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.exception.AccessDeniedException;
import com.trustlens.exception.DuplicateResourceException;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.exception.ValidationException;
import com.trustlens.issuer.dto.*;
import com.trustlens.issuer.entity.*;
import com.trustlens.issuer.repository.IssuerApplicationRepository;
import com.trustlens.issuer.repository.TrustedDocumentRepository;
import com.trustlens.organization.entity.Organization;
import com.trustlens.organization.entity.OrganizationMember;
import com.trustlens.organization.entity.OrganizationStatus;
import com.trustlens.organization.repository.OrganizationMemberRepository;
import com.trustlens.organization.repository.OrganizationRepository;
import com.trustlens.provenance.entity.ProvenanceEventType;
import com.trustlens.provenance.service.ProvenanceService;
import com.trustlens.security.SecurityUtils;
import com.trustlens.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class IssuerServiceImpl implements IssuerService {

    private static final Logger log = LoggerFactory.getLogger(IssuerServiceImpl.class);

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final IssuerApplicationRepository applicationRepository;
    private final TrustedDocumentRepository documentRepository;
    private final DigitalAssetRepository assetRepository;
    private final ProvenanceService provenanceService;

    public IssuerServiceImpl(
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            IssuerApplicationRepository applicationRepository,
            TrustedDocumentRepository documentRepository,
            DigitalAssetRepository assetRepository,
            ProvenanceService provenanceService) {
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.assetRepository = assetRepository;
        this.provenanceService = provenanceService;
    }

    @Override
    @Transactional
    public IssuerApplicationResponse submitApplication(IssuerApplicationRequest request) {
        User currentUser = SecurityUtils.getCurrentUser();

        Organization org = organizationRepository.findByRegistrationIdentifier(request.registrationIdentifier())
                .orElseGet(() -> {
                    Organization newOrg = new Organization();
                    newOrg.setName(request.organizationName().trim());
                    newOrg.setType(request.organizationType());
                    newOrg.setOfficialEmail(request.officialEmail().trim().toLowerCase());
                    newOrg.setWebsite(request.website());
                    newOrg.setRegistrationIdentifier(request.registrationIdentifier().trim());
                    newOrg.setContactPhone(request.contactPhone());
                    newOrg.setAddress(request.address());
                    newOrg.setStatus(OrganizationStatus.PENDING);
                    return organizationRepository.save(newOrg);
                });

        IssuerApplication app = new IssuerApplication();
        app.setOrganization(org);
        app.setApplicant(currentUser);
        app.setStatus(IssuerApplicationStatus.PENDING);
        app.setSupportingDocsMeta(request.supportingDocsMeta());

        app = applicationRepository.save(app);
        log.info("Issuer application submitted by user [{}] for organization [{}]", currentUser.getId(), org.getName());

        return IssuerApplicationResponse.from(app);
    }

    @Override
    @Transactional(readOnly = true)
    public List<IssuerApplicationResponse> getMyApplications() {
        String currentUserId = SecurityUtils.getCurrentUserId();
        return applicationRepository.findByApplicantIdOrderByCreatedAtDesc(currentUserId).stream()
                .map(IssuerApplicationResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public TrustedDocumentResponse registerTrustedDocument(RegisterTrustedDocumentRequest request) {
        User currentUser = SecurityUtils.getCurrentUser();

        // 1. Verify user belongs to an active, approved organization
        List<OrganizationMember> memberships = memberRepository.findByUserId(currentUser.getId());
        OrganizationMember activeMembership = memberships.stream()
                .filter(m -> m.getOrganization().getStatus() == OrganizationStatus.ACTIVE && "ACTIVE".equals(m.getStatus()))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("You are not an authorized issuer of an active approved organization."));

        Organization org = activeMembership.getOrganization();

        // 2. Prevent duplicate registration
        if (documentRepository.findByOrganizationIdAndDocumentIdentifier(org.getId(), request.documentIdentifier()).isPresent()) {
            throw new DuplicateResourceException("A document with identifier '" + request.documentIdentifier() + "' is already registered for this organization.");
        }

        // 3. Find and verify underlying digital asset
        DigitalAsset asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", request.assetId()));

        // 4. Create TrustedDocument
        TrustedDocument doc = new TrustedDocument();
        doc.setOrganization(org);
        doc.setDocumentIdentifier(request.documentIdentifier().trim());
        doc.setDocumentCategory(request.documentCategory());
        doc.setIssuer(currentUser);
        doc.setRecipientReference(request.recipientReference().trim());
        doc.setAsset(asset);
        doc.setSha256Hash(asset.getSha256Hash());
        doc.setIssueDate(request.issueDate());
        doc.setExpiryDate(request.expiryDate());
        doc.setDocumentVersion(1);
        doc.setStatus(TrustedDocumentStatus.ACTIVE);

        doc = documentRepository.save(doc);

        // 5. Link asset to organization and record provenance
        asset.setOrganizationId(org.getId());
        assetRepository.save(asset);

        provenanceService.recordEvent(
                asset.getId(),
                null,
                currentUser.getId(),
                ProvenanceEventType.ISSUER_VERIFIED,
                "Registered into trusted registry by authorized issuer: " + org.getName(),
                asset.getSha256Hash(),
                asset.getSha256Hash(),
                "RegistryID: " + doc.getId() + ", DocID: " + doc.getDocumentIdentifier()
        );

        log.info("Trusted document [{}] registered by [{}] for org [{}]", doc.getDocumentIdentifier(), currentUser.getId(), org.getName());
        return TrustedDocumentResponse.from(doc);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TrustedDocumentResponse> getOrganizationDocuments(Pageable pageable) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        OrganizationMember membership = memberRepository.findByUserId(currentUserId).stream()
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("User does not belong to any organization"));

        return documentRepository.findByOrganizationId(membership.getOrganization().getId(), pageable)
                .map(TrustedDocumentResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public TrustedDocumentResponse getDocumentById(String documentId) {
        TrustedDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("TrustedDocument", "id", documentId));
        return TrustedDocumentResponse.from(doc);
    }

    @Override
    @Transactional
    public void revokeDocument(String documentId, RevokeDocumentRequest request) {
        TrustedDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("TrustedDocument", "id", documentId));

        User currentUser = SecurityUtils.getCurrentUser();
        boolean isOrgMember = memberRepository.existsByOrganizationIdAndUserId(doc.getOrganization().getId(), currentUser.getId());
        boolean isAdmin = SecurityUtils.isAdmin();

        if (!isOrgMember && !isAdmin) {
            throw new AccessDeniedException("Access denied: You cannot revoke documents outside your organization.");
        }

        doc.setStatus(TrustedDocumentStatus.REVOKED);
        doc.setRevocationReason(request.reason());
        doc.setRevokedAt(Instant.now());
        documentRepository.save(doc);

        provenanceService.recordEvent(
                doc.getAsset().getId(),
                null,
                currentUser.getId(),
                ProvenanceEventType.DOCUMENT_REVOKED,
                "Document revoked by issuer: " + request.reason(),
                doc.getSha256Hash(),
                null,
                "DocID: " + doc.getDocumentIdentifier()
        );

        log.warn("Trusted document [{}] was revoked by user [{}]", documentId, currentUser.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public PublicDocumentVerificationResponse verifyPublicDocument(String documentId, String candidateHash) {
        TrustedDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("TrustedDocument", "id", documentId));

        boolean matched = false;
        String message;

        if (doc.getStatus() == TrustedDocumentStatus.REVOKED) {
            message = "This document has been formally REVOKED by the issuing authority on " + doc.getRevokedAt();
        } else if (doc.getStatus() == TrustedDocumentStatus.EXPIRED) {
            message = "This document has expired.";
        } else if (candidateHash != null && !candidateHash.isBlank()) {
            matched = doc.getSha256Hash().equalsIgnoreCase(candidateHash.trim());
            message = matched
                    ? "Cryptographic SHA-256 fingerprint matches the authoritative record registered by " + doc.getOrganization().getName()
                    : "Cryptographic SHA-256 fingerprint does NOT match the registered authoritative record.";
        } else {
            message = "Document record exists and is in status: " + doc.getStatus();
        }

        return new PublicDocumentVerificationResponse(
                doc.getDocumentIdentifier(),
                doc.getOrganization().getName(),
                doc.getDocumentCategory(),
                doc.getStatus(),
                doc.getIssueDate(),
                matched,
                message
        );
    }
}
