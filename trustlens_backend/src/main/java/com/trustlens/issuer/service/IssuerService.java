package com.trustlens.issuer.service;

import com.trustlens.issuer.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface IssuerService {
    IssuerApplicationResponse submitApplication(IssuerApplicationRequest request);
    List<IssuerApplicationResponse> getMyApplications();
    TrustedDocumentResponse registerTrustedDocument(RegisterTrustedDocumentRequest request);
    Page<TrustedDocumentResponse> getOrganizationDocuments(Pageable pageable);
    TrustedDocumentResponse getDocumentById(String documentId);
    void revokeDocument(String documentId, RevokeDocumentRequest request);
    PublicDocumentVerificationResponse verifyPublicDocument(String documentId, String candidateHash);
}
