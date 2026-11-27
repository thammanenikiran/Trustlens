package com.trustlens.integration.research;

import com.trustlens.integration.research.dto.ResearchCompareResponseDto;
import com.trustlens.integration.research.dto.ResearchReportDto;
import com.trustlens.integration.research.dto.SourceMatchDto;

import java.util.List;

public interface ResearchServiceClient {
    boolean isAvailable();
    List<SourceMatchDto> discoverSources(String investigationId, String assetId, String sha256);
    ResearchReportDto researchText(String text, String title, String assetId, Integer maxResults);
    ResearchReportDto researchImage(byte[] fileBytes, String filename, String mimeType, String assetId, String title, byte[] referenceFileBytes, String referenceFilename, String referenceUrl, Integer maxResults);
    ResearchReportDto researchVideo(byte[] fileBytes, String filename, String mimeType, String assetId, String title, Integer maxResults);
    ResearchReportDto researchDocument(byte[] fileBytes, String filename, String mimeType, String assetId, String title, byte[] referenceFileBytes, String referenceFilename, String referenceText, boolean consentToExternalSearch, Integer maxResults);
    ResearchReportDto researchAuto(byte[] fileBytes, String filename, String mimeType, String assetId, String title, String text);
    ResearchCompareResponseDto compareReference(byte[] candidateBytes, String candidateName, String candidateMime, byte[] referenceBytes, String referenceName, String referenceMime, String assetId, String candidateText, String referenceText);
}
