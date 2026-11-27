# Internet Research Engine Integration Contract

**Service Name**: TrustLens Reverse Search & Internet Media Discovery Engine  
**Protocol**: HTTP / REST / JSON  
**Target Port**: 8002  

---

## 1. Specification

When activated (`RESEARCH_ENGINE_ENABLED=true`) and user consent is explicitly provided (`userConsentGranted=true`), the backend queries the Python research service via `HttpResearchServiceClient`.

### Privacy Invariant
Documents marked `PRIVATE` or containing sensitive personal identifiable information (PII) must not be broadcast to public search indexes without explicit user consent.

### Request Schema (`POST /api/v1/research`)
```json
{
  "investigationId": "d748882b-6e93-4a37-b844-3195f2d6509a",
  "assetId": "9ec0d1cb-6510-4822-baae-5444cae44da2",
  "sha256Hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
  "userConsentGranted": true
}
```

### Response Schema
```json
{
  "investigationId": "d748882b-6e93-4a37-b844-3195f2d6509a",
  "sourceMatches": [
    {
      "sourceUrl": "https://reputable-news-archive.org/photo-2023.jpg",
      "title": "Press Conference Photo",
      "publisher": "National News Service",
      "publicationDate": "2023-04-12",
      "similarityScore": 0.96,
      "sourceTrustLevel": "INDEPENDENT_VERIFIED",
      "matchContext": "Original photograph matches visual composition and keyframe histogram."
    }
  ],
  "summary": "1 primary matching archival source located published 14 months prior to claim date."
}
```
