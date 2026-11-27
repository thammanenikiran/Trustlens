package com.trustlens.verification.controller;

import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.common.ApiResponse;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.verification.engine.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/verification")
@Tag(name = "Verification", description = "Direct cryptographic, signature, QR, and comparison verification operations")
public class VerificationController {

    private final HashVerificationEngine hashEngine;
    private final PdfSignatureVerificationEngine signatureEngine;
    private final QrCodeVerificationEngine qrEngine;
    private final DocumentComparisonEngine comparisonEngine;
    private final DigitalAssetRepository assetRepository;

    public VerificationController(
            HashVerificationEngine hashEngine,
            PdfSignatureVerificationEngine signatureEngine,
            QrCodeVerificationEngine qrEngine,
            DocumentComparisonEngine comparisonEngine,
            DigitalAssetRepository assetRepository) {
        this.hashEngine = hashEngine;
        this.signatureEngine = signatureEngine;
        this.qrEngine = qrEngine;
        this.comparisonEngine = comparisonEngine;
        this.assetRepository = assetRepository;
    }

    public record DirectVerifyRequest(String assetId, String referenceAssetId) {}

    @PostMapping("/hash")
    @Operation(summary = "Perform standalone SHA-256 hash verification against registry and reference")
    public ResponseEntity<ApiResponse<HashVerificationEngine.HashVerificationOutput>> verifyHash(
            @RequestBody DirectVerifyRequest request) {
        DigitalAsset asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", request.assetId()));
        DigitalAsset refAsset = request.referenceAssetId() != null
                ? assetRepository.findById(request.referenceAssetId()).orElse(null)
                : null;

        var result = hashEngine.verify(null, asset, refAsset);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/signature")
    @Operation(summary = "Inspect and verify embedded PDF digital signatures and certificates")
    public ResponseEntity<ApiResponse<PdfSignatureVerificationEngine.SignatureResult>> verifySignature(
            @RequestBody DirectVerifyRequest request) {
        DigitalAsset asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", request.assetId()));

        var result = signatureEngine.verify(null, asset);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/qr")
    @Operation(summary = "Extract and decode embedded QR code from image or document")
    public ResponseEntity<ApiResponse<QrCodeVerificationEngine.QrResult>> extractQr(
            @RequestBody DirectVerifyRequest request) {
        DigitalAsset asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", request.assetId()));

        var result = qrEngine.extract(null, asset);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/compare")
    @Operation(summary = "Perform text and binary difference comparison between two documents")
    public ResponseEntity<ApiResponse<DocumentComparisonEngine.ComparisonResult>> compareDocuments(
            @RequestBody DirectVerifyRequest request) {
        DigitalAsset submitted = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset (submitted)", "id", request.assetId()));
        DigitalAsset reference = assetRepository.findById(request.referenceAssetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset (reference)", "id", request.referenceAssetId()));

        var result = comparisonEngine.compare(null, submitted, reference);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
