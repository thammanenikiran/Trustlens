package com.trustlens.integration.research;

import com.trustlens.exception.ServiceUnavailableException;
import com.trustlens.integration.research.dto.ResearchCompareResponseDto;
import com.trustlens.integration.research.dto.ResearchReportDto;
import com.trustlens.integration.research.dto.SourceMatchDto;
import com.trustlens.util.NamedByteArrayResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

@Component
public class HttpResearchServiceClient implements ResearchServiceClient {

    private static final Logger log = LoggerFactory.getLogger(HttpResearchServiceClient.class);

    private final RestTemplate restTemplate;

    @Value("${trustlens.integrations.research-engine.enabled:true}")
    private boolean enabled;

    @Value("${trustlens.integrations.research-engine.url:http://127.0.0.1:8002}")
    private String engineUrl;

    @Value("${trustlens.integrations.research-engine.api-key:}")
    private String apiKey;

    public HttpResearchServiceClient(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
    }

    @Override
    public boolean isAvailable() {
        if (!enabled) return false;
        try {
            ResponseEntity<String> res = restTemplate.getForEntity(engineUrl + "/health", String.class);
            return res.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.debug("Research engine health check failed at {}: {}", engineUrl, e.getMessage());
            return false;
        }
    }

    @Override
    public List<SourceMatchDto> discoverSources(String investigationId, String assetId, String sha256) {
        if (!enabled) {
            throw new ServiceUnavailableException("Research engine is disabled in configuration.");
        }

        try {
            ResearchReportDto report = researchText("SHA256: " + sha256, "Cryptographic origin search", assetId, 10);
            if (report == null || report.sources() == null) {
                return Collections.emptyList();
            }

            List<SourceMatchDto> list = new ArrayList<>();
            for (var s : report.sources()) {
                LocalDate pubDate = null;
                try {
                    if (s.publicationDate() != null) {
                        pubDate = LocalDate.parse(s.publicationDate().substring(0, 10));
                    }
                } catch (Exception ignored) {}

                list.add(new SourceMatchDto(
                        UUID.randomUUID().toString(),
                        s.url(),
                        s.title(),
                        s.domain(),
                        pubDate,
                        s.relevanceScore(),
                        Boolean.TRUE.equals(s.isOfficialDomain()) ? "AUTHORITATIVE_ISSUER" : "UNKNOWN",
                        s.snippet()
                ));
            }
            return list;
        } catch (Exception e) {
            log.error("Failed to discover sources from research engine: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public ResearchReportDto researchText(String text, String title, String assetId, Integer maxResults) {
        if (!enabled) {
            throw new ServiceUnavailableException("Research engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            applyAuthHeaders(headers);

            Map<String, Object> payload = new HashMap<>();
            payload.put("text", text != null ? text : "");
            payload.put("title", title != null ? title : "");
            payload.put("asset_id", assetId);
            payload.put("max_results", maxResults != null ? maxResults : 10);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<ResearchReportDto> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/research/text", entity, ResearchReportDto.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("Research engine text research failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to invoke text research: " + e.getMessage());
        }
    }

    @Override
    public ResearchReportDto researchImage(byte[] fileBytes, String filename, String mimeType, String assetId, String title, byte[] referenceFileBytes, String referenceFilename, String referenceUrl, Integer maxResults) {
        if (!enabled) {
            throw new ServiceUnavailableException("Research engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new NamedByteArrayResource(fileBytes, filename != null ? filename : "image.png"));
            if (assetId != null) body.add("asset_id", assetId);
            if (title != null) body.add("title", title);
            if (referenceFileBytes != null && referenceFileBytes.length > 0) {
                body.add("reference_file", new NamedByteArrayResource(referenceFileBytes, referenceFilename != null ? referenceFilename : "reference.png"));
            }
            if (referenceUrl != null) body.add("reference_url", referenceUrl);
            body.add("max_results", maxResults != null ? maxResults : 10);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<ResearchReportDto> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/research/image", entity, ResearchReportDto.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("Research engine image research failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to invoke image research: " + e.getMessage());
        }
    }

    @Override
    public ResearchReportDto researchVideo(byte[] fileBytes, String filename, String mimeType, String assetId, String title, Integer maxResults) {
        if (!enabled) {
            throw new ServiceUnavailableException("Research engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new NamedByteArrayResource(fileBytes, filename != null ? filename : "video.mp4"));
            if (assetId != null) body.add("asset_id", assetId);
            if (title != null) body.add("title", title);
            body.add("max_results", maxResults != null ? maxResults : 10);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<ResearchReportDto> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/research/video", entity, ResearchReportDto.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("Research engine video research failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to invoke video research: " + e.getMessage());
        }
    }

    @Override
    public ResearchReportDto researchDocument(byte[] fileBytes, String filename, String mimeType, String assetId, String title, byte[] referenceFileBytes, String referenceFilename, String referenceText, boolean consentToExternalSearch, Integer maxResults) {
        if (!enabled) {
            throw new ServiceUnavailableException("Research engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new NamedByteArrayResource(fileBytes, filename != null ? filename : "document.pdf"));
            if (assetId != null) body.add("asset_id", assetId);
            if (title != null) body.add("title", title);
            body.add("consent_to_external_search", consentToExternalSearch);
            if (referenceFileBytes != null && referenceFileBytes.length > 0) {
                body.add("reference_file", new NamedByteArrayResource(referenceFileBytes, referenceFilename != null ? referenceFilename : "reference.pdf"));
            }
            if (referenceText != null) body.add("reference_text", referenceText);
            body.add("max_results", maxResults != null ? maxResults : 10);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<ResearchReportDto> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/research/document", entity, ResearchReportDto.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("Research engine document research failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to invoke document research: " + e.getMessage());
        }
    }

    @Override
    public ResearchReportDto researchAuto(byte[] fileBytes, String filename, String mimeType, String assetId, String title, String text) {
        if (!enabled) {
            throw new ServiceUnavailableException("Research engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            if (fileBytes != null && fileBytes.length > 0) {
                body.add("file", new NamedByteArrayResource(fileBytes, filename != null ? filename : "file"));
            }
            if (assetId != null) body.add("asset_id", assetId);
            if (title != null) body.add("title", title);
            if (text != null) body.add("text", text);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<ResearchReportDto> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/research/auto", entity, ResearchReportDto.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("Research engine auto research failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to invoke auto research: " + e.getMessage());
        }
    }

    @Override
    public ResearchCompareResponseDto compareReference(byte[] candidateBytes, String candidateName, String candidateMime, byte[] referenceBytes, String referenceName, String referenceMime, String assetId, String candidateText, String referenceText) {
        if (!enabled) {
            throw new ServiceUnavailableException("Research engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("candidate_file", new NamedByteArrayResource(candidateBytes, candidateName != null ? candidateName : "candidate"));
            if (referenceBytes != null && referenceBytes.length > 0) {
                body.add("reference_file", new NamedByteArrayResource(referenceBytes, referenceName != null ? referenceName : "reference"));
            }
            if (assetId != null) body.add("asset_id", assetId);
            if (candidateText != null) body.add("candidate_text", candidateText);
            if (referenceText != null) body.add("reference_text", referenceText);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<ResearchCompareResponseDto> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/research/compare-reference", entity, ResearchCompareResponseDto.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("Research engine compareReference failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to compare reference in research engine: " + e.getMessage());
        }
    }

    private HttpHeaders createMultipartHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        applyAuthHeaders(headers);
        return headers;
    }

    private void applyAuthHeaders(HttpHeaders headers) {
        if (apiKey != null && !apiKey.isBlank()) {
            headers.set("X-Internal-Token", apiKey);
            headers.set("Authorization", "Bearer " + apiKey);
        }
    }
}
