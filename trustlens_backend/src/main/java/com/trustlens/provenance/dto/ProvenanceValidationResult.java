package com.trustlens.provenance.dto;

import java.util.List;

public record ProvenanceValidationResult(
        boolean isValid,
        long totalEvents,
        Long compromisedSequenceNumber,
        String details
) {}
