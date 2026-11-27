from typing import Dict, List, Optional, Set, Tuple
from app.schemas.research import (
    EvidenceItem,
    OverallAssessment,
    ProviderExecutionReport,
    ProviderStatus,
    ReferenceMatch,
    SimilarityMeasurement,
    SourceItem,
)
from app.utils.domain_analyzer import extract_domain


class EvidenceEvaluator:
    """
    Evaluates discovered research evidence, reference matches, and provider reports.
    Strictly avoids fabricated credibility percentages or claiming authenticity
    solely based on web search appearances.
    """

    def evaluate_evidence(
        self,
        research_type: str,
        sources: List[SourceItem],
        reference_matches: List[ReferenceMatch],
        similarity_measurements: List[SimilarityMeasurement],
        providers_executed: List[ProviderExecutionReport],
        query_text: Optional[str] = None,
        detected_sensitive_fields: Optional[List[str]] = None
    ) -> Tuple[List[EvidenceItem], List[EvidenceItem], List[str], OverallAssessment]:
        """
        Synthesizes research findings into supporting evidence, conflicting evidence,
        limitations, and a qualitative overall assessment.
        """
        supporting: List[EvidenceItem] = []
        conflicting: List[EvidenceItem] = []
        limitations: List[str] = []
        recommendations: List[str] = []

        # 1. Inspect provider status and note limitations
        missing_providers = [
            p.name for p in providers_executed if p.status == ProviderStatus.MISSING_CREDENTIALS
        ]
        if missing_providers:
            limitations.append(
                f"External research providers not configured: {', '.join(missing_providers)}. "
                "Web and provenance research operated with local analysis only."
            )
            
        error_providers = [
            p.name for p in providers_executed if p.status == ProviderStatus.ERROR
        ]
        if error_providers:
            limitations.append(
                f"External research providers encountered runtime errors: {', '.join(error_providers)}."
            )

        # 2. Check for sensitive document contents
        if detected_sensitive_fields:
            limitations.append(
                f"Sensitive personal identifiers detected in document: {', '.join(detected_sensitive_fields)}. "
                "Document contents were excluded from external search queries to protect confidentiality."
            )

        # 3. Analyze reference matches & similarities
        exact_matches = [m for m in reference_matches if m.match_type == "exact_sha256" or m.similarity_score == 1.0]
        high_similarity_matches = [m for m in reference_matches if m.similarity_score >= 0.85 and m not in exact_matches]
        moderate_similarity_matches = [m for m in reference_matches if 0.60 <= m.similarity_score < 0.85]
        low_similarity_matches = [m for m in reference_matches if m.similarity_score < 0.60]

        for m in exact_matches:
            supporting.append(EvidenceItem(
                claim_or_observation=f"Exact cryptographic SHA-256 match confirmed with reference asset.",
                source_url=m.reference_url,
                supporting=True,
                reasoning="Bit-for-bit identical bytes verify the asset matches the reference exactly.",
                confidence_assessment="exact_cryptographic_verification"
            ))

        for m in high_similarity_matches:
            supporting.append(EvidenceItem(
                claim_or_observation=f"High perceptual similarity ({m.similarity_score * 100:.1f}%) observed with reference ({m.match_type}).",
                source_url=m.reference_url,
                supporting=True,
                reasoning=f"Strong structural similarity observed under {m.match_type}. Possible common origin or derivative.",
                confidence_assessment="high_similarity_match"
            ))

        for m in low_similarity_matches:
            conflicting.append(EvidenceItem(
                claim_or_observation=f"Significant divergence from reference under {m.match_type} (similarity: {m.similarity_score * 100:.1f}%).",
                source_url=m.reference_url,
                supporting=False,
                reasoning="Candidate asset differs substantially from the supplied reference material.",
                confidence_assessment="discrepant_reference"
            ))

        # 4. Analyze public sources and domain authority
        official_sources = [s for s in sources if s.is_official_domain]
        public_sources = [s for s in sources if not s.is_official_domain]
        unique_domains = {s.domain for s in sources if s.domain}

        if official_sources:
            supporting.append(EvidenceItem(
                claim_or_observation=f"Corroborating record located on {len(official_sources)} official/institutional domain(s).",
                source_url=official_sources[0].url,
                supporting=True,
                reasoning=f"Found on authorized domain(s): {', '.join({s.domain for s in official_sources[:3]})}.",
                confidence_assessment="official_domain_corroboration"
            ))

        if len(unique_domains) >= 3:
            supporting.append(EvidenceItem(
                claim_or_observation=f"Topic corroborated across {len(unique_domains)} distinct public domain sources.",
                source_url=None,
                supporting=True,
                reasoning="Multi-source corroboration establishes independent public discussion of the content.",
                confidence_assessment="multi_domain_corroboration"
            ))

        # 5. Media-specific limitations
        if research_type == "image":
            limitations.append(
                "Image provenance discovery cannot guarantee that the earliest discovered public image "
                "is the original creator's capture. Web appearances reflect indexing time, not authorship."
            )
        elif research_type == "video":
            limitations.append(
                "Video keyframe research examines extracted scene frames against public visual indices. "
                "Audio track alterations or temporal splices require multimodal deep forensic analysis."
            )
        elif research_type == "document":
            limitations.append(
                "Document research performs text matching, metadata inspection, and issuer domain verification. "
                "Authoritative verification of official records (e.g., marksheets, certificates) requires authorized "
                "direct integration with certifying authorities (e.g., DigiLocker, NAD, or university registries)."
            )

        # 6. Synthesize overall qualitative assessment
        if exact_matches:
            status = "corroborated"
            summary = (
                "Candidate asset matches an authentic reference bit-for-bit via cryptographic SHA-256 hash. "
                "Content integrity is fully corroborated with the reference."
            )
            recommendations.append("Reference identity confirmed. No further web research required for this asset.")
        elif official_sources and high_similarity_matches:
            status = "corroborated"
            summary = (
                f"Candidate content is corroborated by {len(official_sources)} official domain(s) and exhibits "
                f"strong structural alignment with known reference material."
            )
            recommendations.append("Inspect official records for publication timestamps and digital signatures.")
        elif conflicting and not supporting:
            status = "disputed"
            summary = (
                "Discrepancies identified: candidate asset conflicts with reference material or established public records."
            )
            recommendations.append("Conduct detailed multimodal AI forensic analysis on discrepancies.")
        elif official_sources:
            status = "corroborated"
            summary = (
                f"Candidate topic or claims correspond with records published on {len(official_sources)} official domain(s)."
            )
            recommendations.append("Confirm specific document reference numbers directly on the official portal.")
        elif len(sources) > 0 and len(unique_domains) >= 2:
            status = "corroborated"
            summary = (
                f"Content is referenced across {len(sources)} public web source(s) spanning {len(unique_domains)} domains. "
                "However, no authoritative government or academic verification was found."
            )
            recommendations.append("Verify claims directly with primary originators before concluding authenticity.")
        elif len(sources) == 0 and not reference_matches:
            if missing_providers:
                status = "insufficient_evidence"
                summary = (
                    "Insufficient evidence: required external research providers (such as Brave Search or Google Cloud Vision) "
                    "are not configured. Web provenance lookup could not be executed."
                )
                recommendations.append("Configure external provider API keys in environment variables to enable live web research.")
            else:
                status = "inconclusive"
                summary = (
                    "Inconclusive: No matching public sources or references were discovered across queried providers. "
                    "The content may be novel, private, or not indexed in public registries."
                )
                recommendations.append("Submit a reference asset for direct comparative verification.")
        else:
            status = "inconclusive"
            summary = (
                "Available evidence is inconclusive: preliminary matches found but insufficient corroboration "
                "exists to make a definitive determination."
            )
            recommendations.append("Gather additional independent reference material.")

        assessment = OverallAssessment(
            status=status,
            summary=summary,
            limitations=limitations,
            recommendations=recommendations
        )

        return supporting, conflicting, limitations, assessment
