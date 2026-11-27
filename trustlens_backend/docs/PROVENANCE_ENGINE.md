# TrustLens Provenance Engine

> **Core Research Concept**: *Provenance Not Detection*

## 1. Philosophical Foundation

Conventional AI detectors attempt to predict whether an image or video is "real" or "fake" by scanning for statistical noise or synthesis artifacts. This probabilistic approach suffers from severe limitations:
1. High false-positive rates on compressed, low-light, or camera-filtered media.
2. Fragility against evasion and new generative model architectures.
3. Inability to establish legal or factual evidence of authenticity.

TrustLens approaches authentication from the perspective of **Verifiable Provenance**: establishing authenticity through unbroken custodial history, cryptographic integrity, and institutional trust anchors.

---

## 2. Cryptographic Hash Chaining Mechanism

TrustLens implements an append-only, tamper-evident hash chain for every digital asset:

### Canonical Event Serialization
For each event $i$:
$$\text{Payload}_i = \text{PreviousHash} \parallel \text{SequenceNumber} \parallel \text{EventType} \parallel \text{AssetId} \parallel \text{VersionId} \parallel \text{ActorId} \parallel \text{InputHash} \parallel \text{OutputHash}$$

The cryptographic event hash is calculated deterministically:
$$\text{CurrentEventHash}_i = \text{SHA-256}(\text{Payload}_i)$$

For the initial event ($i = 1$):
$$\text{PreviousHash}_1 = \text{"0000000000000000000000000000000000000000000000000000000000000000"}$$

---

## 3. Provenance Verification Algorithm

The validation endpoint (`GET /api/v1/provenance/{assetId}/validate`) executes the following checks:
1. **Sequence Continuity**: Ensures sequence numbers strictly increment ($1, 2, 3, \dots, n$) with no missing or duplicated records.
2. **Predecessor Linkage**: Verifies that $\text{Event}_i.\text{PreviousHash} == \text{Event}_{i-1}.\text{CurrentEventHash}$.
3. **Payload Recalculation**: Recomputes the canonical payload hash using event attributes and checks against the stored `CurrentEventHash`.

If an unauthorized party alters any row or historical hash in the database, the chain breaks at that exact sequence number, immediately exposing tampering.

---

## 4. Threat Model & Known Limitations

- **Database-Level Chaining**: Hash chaining provides tamper evidence against normal application updates, malicious users, and unauthorized SQL row edits.
- **Privileged DB Administrator Limitation**: A privileged database administrator with full write access could theoretically rewrite the entire table from genesis. To mitigate this in future hardened production phases, external cryptographic anchoring (e.g., RFC 3161 Time-Stamp Authorities, transparency logs, or public ledger checkpoints) can be connected.
