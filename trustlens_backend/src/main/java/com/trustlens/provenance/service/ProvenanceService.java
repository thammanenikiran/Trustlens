package com.trustlens.provenance.service;

import com.trustlens.provenance.dto.ProvenanceEventResponse;
import com.trustlens.provenance.dto.ProvenanceGraphResponse;
import com.trustlens.provenance.dto.ProvenanceValidationResult;
import com.trustlens.provenance.entity.ProvenanceEvent;
import com.trustlens.provenance.entity.ProvenanceEventType;

import java.util.List;

public interface ProvenanceService {
    ProvenanceEvent recordEvent(
            String assetId,
            String versionId,
            String actorId,
            ProvenanceEventType eventType,
            String sourceInfo,
            String inputHash,
            String outputHash,
            String evidenceRef
    );

    List<ProvenanceEventResponse> getTimeline(String assetId);
    ProvenanceValidationResult validateProvenanceChain(String assetId);
    ProvenanceGraphResponse getProvenanceGraph(String assetId);
}
