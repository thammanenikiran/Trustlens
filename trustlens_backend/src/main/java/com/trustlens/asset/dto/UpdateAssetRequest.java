package com.trustlens.asset.dto;

import com.trustlens.asset.entity.AssetVisibility;

public record UpdateAssetRequest(
        AssetVisibility visibility,
        String changeSummary
) {}
