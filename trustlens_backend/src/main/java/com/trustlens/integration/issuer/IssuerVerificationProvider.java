package com.trustlens.integration.issuer;

public interface IssuerVerificationProvider {
    String getProviderName();
    boolean isAvailable();
    ProviderVerificationResult verifyDocument(String documentId, String recipientReference, String sha256Hash);

    record ProviderVerificationResult(
            boolean verified,
            String status, // VERIFIED, NOT_FOUND, NOT_CONFIGURED, AUTHORIZATION_REQUIRED
            String issuerName,
            String message
    ) {}
}
