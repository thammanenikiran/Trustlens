package com.trustlens.asset.controller;

import com.trustlens.asset.dto.*;
import com.trustlens.asset.entity.AssetVisibility;
import com.trustlens.asset.service.DigitalAssetService;
import com.trustlens.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.trustlens.common.PageResponse;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assets")
@Tag(name = "Digital Assets", description = "Secure digital content registration, versioning, and retrieval")
public class DigitalAssetController {

    private final DigitalAssetService assetService;

    public DigitalAssetController(DigitalAssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    @Operation(summary = "List digital assets owned by authenticated user")
    public ResponseEntity<ApiResponse<PageResponse<DigitalAssetResponse>>> listMyAssets(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(assetService.listMyAssets(pageable))));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload and register a new digital asset",
            description = "Uploads a multipart file, calculates SHA-256 integrity hash, stores binary privately, and creates provenance event. Accessible to authenticated users with ROLE_USER or higher."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Asset uploaded and registered successfully",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed for uploaded file or parameters",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required (missing or expired session cookie)",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied or missing/invalid CSRF token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "413", description = "File size exceeds maximum permitted upload limit",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class)))
    })
    public ResponseEntity<ApiResponse<DigitalAssetResponse>> uploadAsset(
            @Parameter(description = "Digital file to upload and authenticate", required = true)
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "Asset access visibility (PRIVATE, ORGANIZATION, PUBLIC)", required = false)
            @RequestParam(value = "visibility", required = false, defaultValue = "PRIVATE") AssetVisibility visibility,
            @Parameter(description = "Optional organization identifier (null for personal private asset)", required = false)
            @RequestParam(value = "organizationId", required = false) String organizationId) {
        DigitalAssetResponse response = assetService.uploadAsset(file, visibility, organizationId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Asset uploaded and registered successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve digital asset metadata by ID")
    public ResponseEntity<ApiResponse<DigitalAssetResponse>> getAssetById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(assetService.getAssetById(id)));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Stream authorized digital asset binary")
    public ResponseEntity<Resource> downloadAssetFile(@PathVariable String id) {
        DigitalAssetResponse meta = assetService.getAssetById(id);
        Resource resource = assetService.downloadAssetFile(id);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.originalFilename() + "\"")
                .body(resource);
    }

    @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Register a new version for an existing digital asset")
    public ResponseEntity<ApiResponse<DigitalAssetResponse>> createNewVersion(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "changeSummary", required = false) String changeSummary) {
        DigitalAssetResponse response = assetService.createNewVersion(id, file, changeSummary);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "New asset version registered successfully"));
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "Retrieve version history of a digital asset")
    public ResponseEntity<ApiResponse<List<AssetVersionResponse>>> getAssetVersions(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(assetService.getAssetVersions(id)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update asset metadata (e.g., visibility)")
    public ResponseEntity<ApiResponse<DigitalAssetResponse>> updateAsset(
            @PathVariable String id,
            @RequestBody UpdateAssetRequest request) {
        return ResponseEntity.ok(ApiResponse.success(assetService.updateAsset(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Archive / soft-delete a digital asset")
    public ResponseEntity<ApiResponse<Void>> deleteAsset(@PathVariable String id) {
        assetService.deleteAsset(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Asset deleted successfully"));
    }
}
