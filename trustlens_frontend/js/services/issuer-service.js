/**
 * TrustLens Authorized Issuer Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const IssuerService = {
  async getProfile() {
    return await apiClient.get(API_ENDPOINTS.ISSUER.PROFILE);
  },

  async registerDocument(formData) {
    return await apiClient.post(API_ENDPOINTS.ISSUER.DOCUMENTS, formData);
  },

  async bulkRegister(formData) {
    return await apiClient.post(API_ENDPOINTS.ISSUER.BULK_REGISTER, formData);
  },

  async getRegisteredDocuments(params = {}) {
    return await apiClient.get(API_ENDPOINTS.ISSUER.DOCUMENTS, params);
  },

  async getVerificationRequests(params = {}) {
    return await apiClient.get(API_ENDPOINTS.ISSUER.VERIFICATION_REQUESTS, params);
  },

  async revokeDocument(documentId, reason = '') {
    return await apiClient.post(API_ENDPOINTS.ISSUER.REVOKE(documentId), { reason });
  },

  async replaceDocument(documentId, formData) {
    return await apiClient.post(API_ENDPOINTS.ISSUER.REPLACE(documentId), formData);
  }
};
