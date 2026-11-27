package com.trustlens.investigation.entity;

public enum AuthenticityAssessment {
    VERIFIED_PROVENANCE,
    INTEGRITY_VERIFIED,
    INTEGRITY_MISMATCH,
    POTENTIALLY_MANIPULATED,
    POTENTIALLY_MISLEADING,
    UNVERIFIED,
    INCONCLUSIVE
}
