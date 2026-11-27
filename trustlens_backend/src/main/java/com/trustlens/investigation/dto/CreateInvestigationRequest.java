package com.trustlens.investigation.dto;

import com.trustlens.asset.entity.FileType;
import com.trustlens.job.entity.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateInvestigationRequest(
        @NotBlank(message = "Asset ID is required")
        String assetId,

        @NotBlank(message = "Investigation title is required")
        String title,

        @NotNull(message = "Content category is required")
        FileType contentCategory,

        String sourceUrl,
        String userClaimContext,
        List<JobType> selectedMethods,
        String referenceAssetId
) {}
