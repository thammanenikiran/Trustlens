package com.trustlens.integration.ai;

import com.trustlens.integration.ai.dto.*;

public interface AiAnalysisClient {
    boolean isAvailable();
    AiAnalysisResponse analyze(AiAnalysisRequest request);
    AiForensicReport analyzeImage(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash);
    AiForensicReport analyzeVideo(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash);
    AiForensicReport analyzeDocument(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash);
    AiForensicReport analyzeAuto(byte[] fileBytes, String filename, String mimeType, String assetId, String referenceHash);
    AiHashVerificationResponse verifyHash(byte[] fileBytes, String filename, String mimeType, String referenceHash);
    AiImageComparisonResponse compareImages(byte[] file1Bytes, String file1Name, String mime1, byte[] file2Bytes, String file2Name, String mime2);
    AiDocumentComparisonResponse compareDocuments(byte[] doc1Bytes, String doc1Name, String mime1, byte[] doc2Bytes, String doc2Name, String mime2);
}
