from app.schemas.research import (
    ProviderExecutionReport,
    ProviderStatus,
    ReferenceMatch,
    SimilarityMeasurement,
    SourceItem,
)
from app.services.evidence_evaluator import EvidenceEvaluator


def test_evaluator_exact_match():
    evaluator = EvidenceEvaluator()
    ref_match = ReferenceMatch(
        reference_id="ref_1",
        match_type="exact_sha256",
        similarity_score=1.0,
        details={}
    )
    measurement = SimilarityMeasurement(
        metric="sha256",
        score=1.0,
        description="Exact hash match",
        is_match=True
    )
    providers = [
        ProviderExecutionReport(
            name="local_verifier",
            status=ProviderStatus.AVAILABLE,
            details=None,
            duration_ms=10.0
        )
    ]

    supporting, conflicting, limitations, overall = evaluator.evaluate_evidence(
        research_type="image",
        sources=[],
        reference_matches=[ref_match],
        similarity_measurements=[measurement],
        providers_executed=providers
    )

    assert len(supporting) == 1
    assert supporting[0].supporting is True
    assert overall.status == "corroborated"
    assert "bit-for-bit" in overall.summary


def test_evaluator_missing_providers_and_pii():
    evaluator = EvidenceEvaluator()
    providers = [
        ProviderExecutionReport(
            name="brave_search",
            status=ProviderStatus.MISSING_CREDENTIALS,
            details="Key missing",
            duration_ms=0.0
        )
    ]

    supporting, conflicting, limitations, overall = evaluator.evaluate_evidence(
        research_type="document",
        sources=[],
        reference_matches=[],
        similarity_measurements=[],
        providers_executed=providers,
        detected_sensitive_fields=["aadhaar_number", "pan_card"]
    )

    assert overall.status == "insufficient_evidence"
    assert any("brave_search" in lim for lim in limitations)
    assert any("aadhaar_number" in lim for lim in limitations)
