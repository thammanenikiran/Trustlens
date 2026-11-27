package com.trustlens.integration.research.dto;

import com.trustlens.integration.research.entity.SourceMatch;

import java.time.LocalDate;

public record SourceMatchDto(
        String id,
        String sourceUrl,
        String title,
        String publisher,
        LocalDate publicationDate,
        Double similarityScore,
        String sourceTrustLevel,
        String matchContext
) {
    public static SourceMatchDto from(SourceMatch m) {
        return new SourceMatchDto(
                m.getId(),
                m.getSourceUrl(),
                m.getTitle(),
                m.getPublisher(),
                m.getPublicationDate(),
                m.getSimilarityScore(),
                m.getSourceTrustLevel(),
                m.getMatchContext()
        );
    }
}
