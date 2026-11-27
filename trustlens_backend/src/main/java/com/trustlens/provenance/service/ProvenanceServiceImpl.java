package com.trustlens.provenance.service;

import com.trustlens.asset.entity.AssetVersion;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.AssetVersionRepository;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.provenance.dto.ProvenanceEventResponse;
import com.trustlens.provenance.dto.ProvenanceGraphResponse;
import com.trustlens.provenance.dto.ProvenanceValidationResult;
import com.trustlens.provenance.entity.ProvenanceEvent;
import com.trustlens.provenance.entity.ProvenanceEventType;
import com.trustlens.provenance.entity.ProvenanceRelationship;
import com.trustlens.provenance.repository.ProvenanceEventRepository;
import com.trustlens.provenance.repository.ProvenanceRelationshipRepository;
import com.trustlens.util.CryptoUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProvenanceServiceImpl implements ProvenanceService {

    private static final Logger log = LoggerFactory.getLogger(ProvenanceServiceImpl.class);

    private final ProvenanceEventRepository eventRepository;
    private final ProvenanceRelationshipRepository relationshipRepository;
    private final DigitalAssetRepository assetRepository;
    private final AssetVersionRepository versionRepository;

    public ProvenanceServiceImpl(
            ProvenanceEventRepository eventRepository,
            ProvenanceRelationshipRepository relationshipRepository,
            DigitalAssetRepository assetRepository,
            AssetVersionRepository versionRepository) {
        this.eventRepository = eventRepository;
        this.relationshipRepository = relationshipRepository;
        this.assetRepository = assetRepository;
        this.versionRepository = versionRepository;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public synchronized ProvenanceEvent recordEvent(
            String assetId,
            String versionId,
            String actorId,
            ProvenanceEventType eventType,
            String sourceInfo,
            String inputHash,
            String outputHash,
            String evidenceRef) {

        Optional<ProvenanceEvent> latestOpt = eventRepository.findTopByAssetIdOrderBySequenceNumberDesc(assetId);

        long nextSequence = latestOpt.map(e -> e.getSequenceNumber() + 1).orElse(1L);
        String previousHash = latestOpt.map(ProvenanceEvent::getCurrentEventHash).orElse(ProvenanceEvent.GENESIS_HASH);

        String canonicalPayload = buildCanonicalPayload(
                previousHash,
                nextSequence,
                eventType.name(),
                assetId,
                versionId,
                actorId,
                inputHash,
                outputHash
        );
        String currentHash = CryptoUtils.sha256Hex(canonicalPayload);

        ProvenanceEvent event = new ProvenanceEvent();
        event.setAssetId(assetId);
        event.setVersionId(versionId);
        event.setActorId(actorId);
        event.setEventType(eventType);
        event.setSequenceNumber(nextSequence);
        event.setSourceInfo(sourceInfo);
        event.setInputHash(inputHash);
        event.setOutputHash(outputHash);
        event.setPreviousEventHash(previousHash);
        event.setCurrentEventHash(currentHash);
        event.setSupportingEvidenceRef(evidenceRef);
        event.setCreatedAt(Instant.now());

        event = eventRepository.save(event);
        log.info("Recorded provenance event [{}] for asset [{}] seq: {}", eventType, assetId, nextSequence);
        return event;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProvenanceEventResponse> getTimeline(String assetId) {
        return eventRepository.findByAssetIdOrderBySequenceNumberAsc(assetId).stream()
                .map(ProvenanceEventResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProvenanceValidationResult validateProvenanceChain(String assetId) {
        List<ProvenanceEvent> events = eventRepository.findByAssetIdOrderBySequenceNumberAsc(assetId);
        if (events.isEmpty()) {
            return new ProvenanceValidationResult(true, 0, null, "No provenance events registered for asset");
        }

        String expectedPreviousHash = ProvenanceEvent.GENESIS_HASH;
        long expectedSequence = 1L;

        for (ProvenanceEvent event : events) {
            if (event.getSequenceNumber() != expectedSequence) {
                return new ProvenanceValidationResult(
                        false,
                        events.size(),
                        event.getSequenceNumber(),
                        String.format("Sequence gap or out-of-order event at sequence %d. Expected: %d", event.getSequenceNumber(), expectedSequence)
                );
            }

            if (!event.getPreviousEventHash().equalsIgnoreCase(expectedPreviousHash)) {
                return new ProvenanceValidationResult(
                        false,
                        events.size(),
                        event.getSequenceNumber(),
                        String.format("Cryptographic chain broken at sequence %d: Previous hash does not match predecessor hash.", event.getSequenceNumber())
                );
            }

            String recomputedPayload = buildCanonicalPayload(
                    event.getPreviousEventHash(),
                    event.getSequenceNumber(),
                    event.getEventType().name(),
                    event.getAssetId(),
                    event.getVersionId(),
                    event.getActorId(),
                    event.getInputHash(),
                    event.getOutputHash()
            );
            String recomputedHash = CryptoUtils.sha256Hex(recomputedPayload);

            if (!recomputedHash.equalsIgnoreCase(event.getCurrentEventHash())) {
                return new ProvenanceValidationResult(
                        false,
                        events.size(),
                        event.getSequenceNumber(),
                        String.format("Tamper detected: Event hash mismatch at sequence %d. Stored: %s, Recomputed: %s",
                                event.getSequenceNumber(), event.getCurrentEventHash(), recomputedHash)
                );
            }

            expectedPreviousHash = event.getCurrentEventHash();
            expectedSequence++;
        }

        return new ProvenanceValidationResult(
                true,
                events.size(),
                null,
                "Cryptographic provenance chain integrity verified across all " + events.size() + " events"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ProvenanceGraphResponse getProvenanceGraph(String assetId) {
        DigitalAsset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", assetId));

        List<ProvenanceGraphResponse.Node> nodes = new ArrayList<>();
        List<ProvenanceGraphResponse.Edge> edges = new ArrayList<>();

        nodes.add(new ProvenanceGraphResponse.Node(
                asset.getId(),
                asset.getOriginalFilename(),
                "DIGITAL_ASSET",
                java.util.Map.of("sha256", asset.getSha256Hash(), "currentVersion", asset.getCurrentVersionNumber())
        ));

        List<AssetVersion> versions = versionRepository.findByAssetIdOrderByVersionNumberDesc(assetId);
        for (AssetVersion v : versions) {
            String vNodeId = "version_" + v.getId();
            nodes.add(new ProvenanceGraphResponse.Node(
                    vNodeId,
                    "v" + v.getVersionNumber() + " - " + v.getOriginalFilename(),
                    "ASSET_VERSION",
                    java.util.Map.of("versionNumber", v.getVersionNumber(), "hash", v.getSha256Hash())
            ));
            edges.add(new ProvenanceGraphResponse.Edge(asset.getId(), vNodeId, "HAS_VERSION"));
            if (v.getParentVersionId() != null) {
                edges.add(new ProvenanceGraphResponse.Edge("version_" + v.getParentVersionId(), vNodeId, "DERIVED_FROM"));
            }
        }

        List<ProvenanceRelationship> rels = relationshipRepository.findByParentAssetIdOrChildAssetId(assetId, assetId);
        for (ProvenanceRelationship r : rels) {
            edges.add(new ProvenanceGraphResponse.Edge(r.getParentAssetId(), r.getChildAssetId(), r.getRelationshipType()));
        }

        return new ProvenanceGraphResponse(assetId, nodes, edges);
    }

    private String buildCanonicalPayload(
            String previousHash,
            long sequenceNumber,
            String eventType,
            String assetId,
            String versionId,
            String actorId,
            String inputHash,
            String outputHash) {
        return (previousHash != null ? previousHash : "") + "|" +
                sequenceNumber + "|" +
                eventType + "|" +
                assetId + "|" +
                (versionId != null ? versionId : "") + "|" +
                (actorId != null ? actorId : "SYSTEM") + "|" +
                (inputHash != null ? inputHash : "") + "|" +
                (outputHash != null ? outputHash : "");
    }
}
