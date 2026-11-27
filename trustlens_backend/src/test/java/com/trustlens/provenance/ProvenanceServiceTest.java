package com.trustlens.provenance;

import com.trustlens.asset.repository.AssetVersionRepository;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.provenance.dto.ProvenanceValidationResult;
import com.trustlens.provenance.entity.ProvenanceEvent;
import com.trustlens.provenance.entity.ProvenanceEventType;
import com.trustlens.provenance.repository.ProvenanceEventRepository;
import com.trustlens.provenance.repository.ProvenanceRelationshipRepository;
import com.trustlens.provenance.service.ProvenanceServiceImpl;
import com.trustlens.util.CryptoUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProvenanceServiceTest {

    @Mock
    private ProvenanceEventRepository eventRepository;

    @Mock
    private ProvenanceRelationshipRepository relationshipRepository;

    @Mock
    private DigitalAssetRepository assetRepository;

    @Mock
    private AssetVersionRepository versionRepository;

    private ProvenanceServiceImpl provenanceService;

    @BeforeEach
    void setUp() {
        provenanceService = new ProvenanceServiceImpl(eventRepository, relationshipRepository, assetRepository, versionRepository);
    }

    @Test
    @DisplayName("Should record initial event chained from GENESIS hash")
    void shouldRecordInitialEventFromGenesis() {
        when(eventRepository.findTopByAssetIdOrderBySequenceNumberDesc("asset-1")).thenReturn(Optional.empty());
        when(eventRepository.save(any(ProvenanceEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProvenanceEvent event = provenanceService.recordEvent(
                "asset-1",
                "ver-1",
                "user-1",
                ProvenanceEventType.ASSET_REGISTERED,
                "Initial registration",
                null,
                "abc123hash",
                null
        );

        assertNotNull(event);
        assertEquals(1L, event.getSequenceNumber());
        assertEquals(ProvenanceEvent.GENESIS_HASH, event.getPreviousEventHash());
        assertNotNull(event.getCurrentEventHash());
    }

    @Test
    @DisplayName("Should validate unbroken cryptographic hash chain successfully")
    void shouldValidateUnbrokenChain() {
        String assetId = "asset-test";
        List<ProvenanceEvent> events = new ArrayList<>();

        // Event 1
        ProvenanceEvent e1 = new ProvenanceEvent();
        e1.setAssetId(assetId);
        e1.setSequenceNumber(1L);
        e1.setEventType(ProvenanceEventType.ASSET_REGISTERED);
        e1.setPreviousEventHash(ProvenanceEvent.GENESIS_HASH);
        e1.setActorId("user-1");
        e1.setInputHash(null);
        e1.setOutputHash("hash1");
        String payload1 = ProvenanceEvent.GENESIS_HASH + "|1|ASSET_REGISTERED|" + assetId + "||user-1||hash1";
        e1.setCurrentEventHash(CryptoUtils.sha256Hex(payload1));
        events.add(e1);

        // Event 2
        ProvenanceEvent e2 = new ProvenanceEvent();
        e2.setAssetId(assetId);
        e2.setSequenceNumber(2L);
        e2.setEventType(ProvenanceEventType.FILE_UPLOADED);
        e2.setPreviousEventHash(e1.getCurrentEventHash());
        e2.setActorId("user-1");
        e2.setInputHash("hash1");
        e2.setOutputHash("hash1");
        String payload2 = e1.getCurrentEventHash() + "|2|FILE_UPLOADED|" + assetId + "||user-1|hash1|hash1";
        e2.setCurrentEventHash(CryptoUtils.sha256Hex(payload2));
        events.add(e2);

        when(eventRepository.findByAssetIdOrderBySequenceNumberAsc(assetId)).thenReturn(events);

        ProvenanceValidationResult result = provenanceService.validateProvenanceChain(assetId);

        assertTrue(result.isValid());
        assertEquals(2, result.totalEvents());
        assertNull(result.compromisedSequenceNumber());
    }

    @Test
    @DisplayName("Should detect tamper when hash chain sequence is compromised")
    void shouldDetectTamperedChain() {
        String assetId = "asset-compromised";
        List<ProvenanceEvent> events = new ArrayList<>();

        ProvenanceEvent e1 = new ProvenanceEvent();
        e1.setAssetId(assetId);
        e1.setSequenceNumber(1L);
        e1.setEventType(ProvenanceEventType.ASSET_REGISTERED);
        e1.setPreviousEventHash(ProvenanceEvent.GENESIS_HASH);
        e1.setActorId("user-1");
        String payload1 = ProvenanceEvent.GENESIS_HASH + "|1|ASSET_REGISTERED|" + assetId + "||user-1||";
        e1.setCurrentEventHash(CryptoUtils.sha256Hex(payload1));
        events.add(e1);

        ProvenanceEvent e2 = new ProvenanceEvent();
        e2.setAssetId(assetId);
        e2.setSequenceNumber(2L);
        e2.setEventType(ProvenanceEventType.FILE_UPLOADED);
        e2.setPreviousEventHash("wrongPreviousHash"); // Broken link!
        e2.setActorId("user-1");
        String payload2 = "wrongPreviousHash|2|FILE_UPLOADED|" + assetId + "||user-1||";
        e2.setCurrentEventHash(CryptoUtils.sha256Hex(payload2));
        events.add(e2);

        when(eventRepository.findByAssetIdOrderBySequenceNumberAsc(assetId)).thenReturn(events);

        ProvenanceValidationResult result = provenanceService.validateProvenanceChain(assetId);

        assertFalse(result.isValid());
        assertEquals(2L, result.compromisedSequenceNumber());
    }
}
