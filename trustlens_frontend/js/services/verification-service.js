/**
 * TrustLens Verification Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const VerificationService = {
  async verifyHash(hash) {
    return await apiClient.post(API_ENDPOINTS.VERIFICATION.HASH, { hash });
  },

  async verifySignature(formData) {
    return await apiClient.post(API_ENDPOINTS.VERIFICATION.SIGNATURE, formData);
  },

  async verifyIssuer(issuerId, documentId) {
    return await apiClient.post(API_ENDPOINTS.VERIFICATION.ISSUER, { issuerId, documentId });
  },

  async compareReference(formData) {
    return await apiClient.post(API_ENDPOINTS.VERIFICATION.COMPARE, formData);
  },

  async verifyOfficialDocument(formData) {
    return await apiClient.post(API_ENDPOINTS.VERIFICATION.OFFICIAL_DOCUMENT, formData);
  }
};
