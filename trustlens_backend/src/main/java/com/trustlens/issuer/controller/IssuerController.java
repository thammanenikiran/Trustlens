package com.trustlens.issuer.controller;

import com.trustlens.common.ApiResponse;
import com.trustlens.common.PageResponse;
import com.trustlens.issuer.dto.*;
import com.trustlens.issuer.service.IssuerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Trusted Issuers", description = "Authoritative document registry, organization issuer onboarding, and revocation")
public class IssuerController {

    private final IssuerService issuerService;

    public IssuerController(IssuerService issuerService) {
        this.issuerService = issuerService;
    }

    @PostMapping("/issuers/applications")
    @Operation(summary = "Submit an application to become a verified trusted issuer")
    public ResponseEntity<ApiResponse<IssuerApplicationResponse>> submitApplication(
            @Valid @RequestBody IssuerApplicationRequest request) {
        IssuerApplicationResponse response = issuerService.submitApplication(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Issuer application submitted successfully and queued for administrative review"));
    }

    @GetMapping("/issuers/applications/me")
    @Operation(summary = "Get current user's submitted issuer applications")
    public ResponseEntity<ApiResponse<List<IssuerApplicationResponse>>> getMyApplications() {
        return ResponseEntity.ok(ApiResponse.success(issuerService.getMyApplications()));
    }

    @PostMapping("/issuers/documents")
    @Operation(summary = "Register an authoritative official document into the trusted registry")
    public ResponseEntity<ApiResponse<TrustedDocumentResponse>> registerDocument(
            @Valid @RequestBody RegisterTrustedDocumentRequest request) {
        TrustedDocumentResponse response = issuerService.registerTrustedDocument(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Document registered into authoritative trusted registry"));
    }

    @GetMapping("/issuers/documents")
    @Operation(summary = "List documents registered by authenticated organization")
    public ResponseEntity<ApiResponse<PageResponse<TrustedDocumentResponse>>> getOrganizationDocuments(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(issuerService.getOrganizationDocuments(pageable))));
    }

    @GetMapping("/issuers/documents/{id}")
    @Operation(summary = "Retrieve authoritative document record details by ID")
    public ResponseEntity<ApiResponse<TrustedDocumentResponse>> getDocumentById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(issuerService.getDocumentById(id)));
    }

    @PostMapping("/issuers/documents/{id}/revoke")
    @Operation(summary = "Revoke a registered official document")
    public ResponseEntity<ApiResponse<Void>> revokeDocument(
            @PathVariable String id,
            @Valid @RequestBody RevokeDocumentRequest request) {
        issuerService.revokeDocument(id, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Document successfully revoked"));
    }

    @GetMapping("/verification/public/{id}")
    @Operation(summary = "Public document verification query with privacy-preserving minimum disclosure")
    public ResponseEntity<ApiResponse<PublicDocumentVerificationResponse>> verifyPublicDocument(
            @PathVariable String id,
            @RequestParam(value = "hash", required = false) String candidateHash) {
        return ResponseEntity.ok(ApiResponse.success(issuerService.verifyPublicDocument(id, candidateHash)));
    }
}
