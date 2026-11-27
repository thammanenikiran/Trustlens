# TrustLens External Integrations Guide

TrustLens defines clean, decoupled service interfaces for external systems that will be developed or integrated in future phases:

## 1. Python Multimodal AI Engine
- **Interface**: `com.trustlens.integration.ai.AiAnalysisClient`
- **Adapter**: `HttpAiAnalysisClient`
- **Default State**: Disabled (`trustlens.integrations.ai-engine.enabled=false`)
- **Policy**: When disabled, analysis jobs return explicit `SERVICE_UNAVAILABLE` or `SKIPPED` statuses with clear explanations. TrustLens **never** simulates AI results with sleep timers, random percentages, or dummy responses.

## 2. Internet Source Research Engine
- **Interface**: `com.trustlens.integration.research.ResearchServiceClient`
- **Adapter**: `HttpResearchServiceClient`
- **Default State**: Disabled (`trustlens.integrations.research-engine.enabled=false`)
- **Privacy & Consent Gate**: Querying external search engines with document attributes requires explicit user consent (`userConsentGranted=true`). External research cannot be executed without user authorization.

## 3. Trusted Institutional Gateways
- **Interface**: `com.trustlens.integration.issuer.IssuerVerificationProvider`
- **Adapters**: `DigiLockerVerificationProvider`
- **Default State**: Returns `NOT_CONFIGURED` until institutional credentials and formal API approvals are secured.
