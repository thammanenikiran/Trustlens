# AI Engine Integration Contract

**Service Name**: TrustLens Python Multimodal AI Engine  
**Protocol**: HTTP / REST / JSON  
**Target Port**: 8001  

---

## 1. Specification

When activated (`AI_ENGINE_ENABLED=true`), the Java backend delegates advanced neural network inspection to the external Python engine via `HttpAiAnalysisClient`.

### Request Schema (`POST /api/v1/analyze`)
```json
{
  "investigationId": "d748882b-6e93-4a37-b844-3195f2d6509a",
  "analysisJobId": "416cfb0b-60a6-42d1-9da2-0c14f5262c59",
  "assetId": "9ec0d1cb-6510-4822-baae-5444cae44da2",
  "assetStorageKey": "5a41767d-9445-47fe-bbd1-558e80ef6d62.png",
  "mimeType": "image/png",
  "requestedMethods": [
    "IMAGE_FORENSIC",
    "AI_GENERATED_DETECTION",
    "ERROR_LEVEL_ANALYSIS"
  ]
}
```

### Response Schema
```json
{
  "investigationId": "d748882b-6e93-4a37-b844-3195f2d6509a",
  "analysisJobId": "416cfb0b-60a6-42d1-9da2-0c14f5262c59",
  "status": "COMPLETED",
  "findings": "Error level analysis reveals non-uniform compression grids in localized upper facial region.",
  "modelIdentifier": "TrustLens-ForensicNet-v2",
  "modelVersion": "2.4.1",
  "confidence": 0.89,
  "supportingEvidence": {
    "heatmapUrl": "/forensics/heatmaps/d748882b.png",
    "splicingProbability": 0.82
  },
  "limitations": "Model trained primarily on uncompressed DSLR photographs; social media re-compression may influence high-frequency residuals."
}
```
