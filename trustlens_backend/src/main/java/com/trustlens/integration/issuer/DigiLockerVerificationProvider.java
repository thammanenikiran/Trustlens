package com.trustlens.integration.issuer;

import com.trustlens.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DigiLockerVerificationProvider implements IssuerVerificationProvider {

    @Value("${trustlens.integrations.digilocker.enabled:false}")
    private boolean enabled;

    @Override
    public String getProviderName() {
        return "DigiLocker";
    }

    @Override
    public boolean isAvailable() {
        return enabled;
    }

    @Override
    public ProviderVerificationResult verifyDocument(String documentId, String recipientReference, String sha256Hash) {
        if (!enabled) {
            return new ProviderVerificationResult(
                    false,
                    "NOT_CONFIGURED",
                    "National Digital Locker",
                    "DigiLocker external integration is not configured or activated."
            );
        }
        throw new ServiceUnavailableException("DigiLocker API credentials not supplied.");
    }
}
