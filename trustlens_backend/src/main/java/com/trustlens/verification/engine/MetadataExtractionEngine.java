package com.trustlens.verification.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.entity.FileMetadata;
import com.trustlens.asset.repository.FileMetadataRepository;
import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.storage.StorageService;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class MetadataExtractionEngine {

    private static final Logger log = LoggerFactory.getLogger(MetadataExtractionEngine.class);

    private final StorageService storageService;
    private final FileMetadataRepository metadataRepository;
    private final EvidenceItemRepository evidenceRepository;
    private final ObjectMapper objectMapper;

    public MetadataExtractionEngine(
            StorageService storageService,
            FileMetadataRepository metadataRepository,
            EvidenceItemRepository evidenceRepository,
            ObjectMapper objectMapper) {
        this.storageService = storageService;
        this.metadataRepository = metadataRepository;
        this.evidenceRepository = evidenceRepository;
        this.objectMapper = objectMapper;
    }

    public FileMetadata extract(Investigation investigation, DigitalAsset asset) {
        Metadata metadata = new Metadata();
        AutoDetectParser parser = new AutoDetectParser();
        BodyContentHandler handler = new BodyContentHandler(-1); // No character limit
        ParseContext context = new ParseContext();

        Map<String, String> rawMap = new HashMap<>();
        try (InputStream stream = storageService.retrieve(asset.getStorageKey())) {
            parser.parse(stream, handler, metadata, context);
            for (String name : metadata.names()) {
                rawMap.put(name, metadata.get(name));
            }
        } catch (Exception e) {
            log.error("Failed to extract metadata from asset {}: {}", asset.getId(), e.getMessage());
        }

        FileMetadata fileMetadata = new FileMetadata();
        fileMetadata.setAsset(asset);

        // Extract image-specific properties if present
        String make = rawMap.get("Make");
        if (make == null) make = rawMap.get("tiff:Make");
        fileMetadata.setCameraMake(make);

        String model = rawMap.get("Model");
        if (model == null) model = rawMap.get("tiff:Model");
        fileMetadata.setCameraModel(model);

        String software = rawMap.get("Software");
        if (software == null) software = rawMap.get("xmp:CreatorTool");
        if (software == null) software = rawMap.get("pdf:producer");
        fileMetadata.setSoftware(software);

        String width = rawMap.get("Image Width");
        String height = rawMap.get("Image Height");
        if (width != null && height != null) {
            fileMetadata.setDimensions(width + "x" + height);
        }

        fileMetadata.setExifPresent(make != null || model != null || rawMap.containsKey("Exif SubIFD"));

        // Date extraction
        String dateStr = rawMap.get(TikaCoreProperties.CREATED.getName());
        if (dateStr == null) dateStr = rawMap.get("Date/Time Original");
        if (dateStr != null) {
            try {
                fileMetadata.setCreationTimestamp(Instant.parse(dateStr));
            } catch (Exception ignored) {}
        }

        try {
            fileMetadata.setRawMetadataJson(objectMapper.writeValueAsString(rawMap));
            Map<String, Object> extractedFields = new HashMap<>();
            if (software != null) extractedFields.put("software", software);
            if (make != null) extractedFields.put("cameraMake", make);
            if (model != null) extractedFields.put("cameraModel", model);
            if (fileMetadata.getDimensions() != null) extractedFields.put("dimensions", fileMetadata.getDimensions());
            fileMetadata.setExtractedFieldsJson(objectMapper.writeValueAsString(extractedFields));
        } catch (Exception ignored) {}

        fileMetadata = metadataRepository.save(fileMetadata);

        // Create EvidenceItem
        EvidenceItem evidence = new EvidenceItem();
        evidence.setInvestigation(investigation);
        evidence.setCategory(EvidenceCategory.METADATA);
        evidence.setSource("ApacheTikaEngine");
        String finding = String.format("Extracted %d metadata attributes. Camera: %s %s, Tool/Software: %s",
                rawMap.size(),
                make != null ? make : "N/A",
                model != null ? model : "N/A",
                software != null ? software : "None indicated");
        evidence.setFinding(finding);
        evidence.setVerificationStatus("VERIFIED");
        evidence.setReferenceTrustLevel(ReferenceTrustLevel.UNKNOWN);
        evidence.setSupportingDetailsJson(fileMetadata.getExtractedFieldsJson());
        evidence.setLimitations("Embedded file metadata can be easily forged, modified, or stripped by photo editing tools. Treated as untrusted evidence.");
        evidenceRepository.save(evidence);

        return fileMetadata;
    }
}
