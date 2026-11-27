package com.trustlens.integration.ai;

import com.trustlens.exception.ServiceUnavailableException;
import com.trustlens.integration.ai.dto.*;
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

@Component
public class HttpAiAnalysisClient implements AiAnalysisClient {

    private static final Logger log = LoggerFactory.getLogger(HttpAiAnalysisClient.class);

    private final RestTemplate restTemplate;
    private final RestTemplate videoRestTemplate;

    @Value("${trustlens.integrations.ai-engine.enabled:true}")
    private boolean enabled;

    @Value("${trustlens.integrations.ai-engine.url:http://127.0.0.1:8001}")
    private String engineUrl;

    @Value("${trustlens.integrations.ai-engine.api-key:}")
    private String apiKey;

    public HttpAiAnalysisClient(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(60))
                .build();
        this.videoRestTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(120))
                .build();
    }

    @Override
    public boolean isAvailable() {
        if (!enabled) return false;
        try {
            ResponseEntity<String> res = restTemplate.getForEntity(engineUrl + "/health", String.class);
            return res.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.debug("AI Engine health probe failed at {}: {}", engineUrl, e.getMessage());
            return false;
        }
    }

    @Override
    public AiForensicReport analyzeImage(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash) {
        return postForensicAnalysis(restTemplate, "/api/v1/analyze/image", fileBytes, filename, mimeType, assetId, referenceHash);
    }

    @Override
    public AiForensicReport analyzeVideo(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash) {
        return postForensicAnalysis(videoRestTemplate, "/api/v1/analyze/video", fileBytes, filename, mimeType, assetId, referenceHash);
    }

    @Override
    public AiForensicReport analyzeDocument(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash) {
        return postForensicAnalysis(restTemplate, "/api/v1/analyze/document", fileBytes, filename, mimeType, assetId, referenceHash);
    }

    @Override
    public AiForensicReport analyzeAuto(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash) {
        return postForensicAnalysis(restTemplate, "/api/v1/analyze/auto", fileBytes, filename, mimeType, assetId, referenceHash);
    }

    private AiForensicReport postForensicAnalysis(
            RestTemplate template,
            String endpointPath,
            byte[] fileBytes,
            String filename,
            String mimeType,
            String assetId,
            String referenceHash) {
        if (!enabled) {
            throw new ServiceUnavailableException("AI forensic analysis engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new NamedByteArrayResource(fileBytes, filename != null ? filename : "sample_file"));
            if (assetId != null && !assetId.isBlank()) {
                body.add("asset_id", assetId);
            }
            if (referenceHash != null && !referenceHash.isBlank()) {
                body.add("reference_hash", referenceHash);
            }

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<AiForensicReport> response = template.postForEntity(
                    engineUrl + endpointPath, entity, AiForensicReport.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return response.getBody();
            }
            throw new ServiceUnavailableException("AI engine returned non-successful status: " + response.getStatusCode());
        } catch (Exception e) {
            log.error("AI engine call failed at {}{}: {}", engineUrl, endpointPath, e.getMessage());
            throw new ServiceUnavailableException("Failed to invoke AI forensic analysis at " + endpointPath + ": " + e.getMessage());
        }
    }

    @Override
    public AiHashVerificationResponse verifyHash(byte[] fileBytes, String filename, String mimeType, String referenceHash) {
        if (!enabled) {
            throw new ServiceUnavailableException("AI forensic analysis engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new NamedByteArrayResource(fileBytes, filename != null ? filename : "file"));
            if (referenceHash != null && !referenceHash.isBlank()) {
                body.add("reference_hash", referenceHash);
            }

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<AiHashVerificationResponse> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/verify/hash", entity, AiHashVerificationResponse.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("AI engine verifyHash failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to verify hash with AI engine: " + e.getMessage());
        }
    }

    @Override
    public AiImageComparisonResponse compareImages(byte[] file1Bytes, String file1Name, String mime1, byte[] file2Bytes, String file2Name, String mime2) {
        if (!enabled) {
            throw new ServiceUnavailableException("AI forensic analysis engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file1", new NamedByteArrayResource(file1Bytes, file1Name != null ? file1Name : "file1.png"));
            body.add("file2", new NamedByteArrayResource(file2Bytes, file2Name != null ? file2Name : "file2.png"));

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<AiImageComparisonResponse> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/compare/images", entity, AiImageComparisonResponse.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("AI engine compareImages failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to compare images with AI engine: " + e.getMessage());
        }
    }

    @Override
    public AiDocumentComparisonResponse compareDocuments(byte[] doc1Bytes, String doc1Name, String mime1, byte[] doc2Bytes, String doc2Name, String mime2) {
        if (!enabled) {
            throw new ServiceUnavailableException("AI forensic analysis engine is disabled in configuration.");
        }

        try {
            HttpHeaders headers = createMultipartHeaders();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("doc1", new NamedByteArrayResource(doc1Bytes, doc1Name != null ? doc1Name : "doc1.pdf"));
            body.add("doc2", new NamedByteArrayResource(doc2Bytes, doc2Name != null ? doc2Name : "doc2.pdf"));

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<AiDocumentComparisonResponse> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/compare/documents", entity, AiDocumentComparisonResponse.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("AI engine compareDocuments failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to compare documents with AI engine: " + e.getMessage());
        }
    }

    @Override
    public AiAnalysisResponse analyze(AiAnalysisRequest request) {
        if (!enabled) {
            throw new ServiceUnavailableException("AI analysis service is not enabled.");
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (apiKey != null && !apiKey.isBlank()) {
                headers.set("X-API-Key", apiKey);
                headers.set("X-Internal-Token", apiKey);
            }
            HttpEntity<AiAnalysisRequest> entity = new HttpEntity<>(request, headers);
            ResponseEntity<AiAnalysisResponse> response = restTemplate.postForEntity(
                    engineUrl + "/api/v1/analyze", entity, AiAnalysisResponse.class);
            return response.getBody();
        } catch (Exception e) {
            log.error("AI engine analyze request failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Failed to invoke AI analysis: " + e.getMessage());
        }
    }

    private HttpHeaders createMultipartHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        if (apiKey != null && !apiKey.isBlank()) {
            headers.set("X-API-Key", apiKey);
            headers.set("X-Internal-Token", apiKey);
        }
        return headers;
    }
}
