/**
 * TrustLens Source Discovery Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const SourceService = {
  async searchSources(formData) {
    return await apiClient.post(API_ENDPOINTS.SOURCES.SEARCH, formData);
  },

  async getSourcesByInvestigation(investigationId) {
    return await apiClient.get(API_ENDPOINTS.SOURCES.BY_INVESTIGATION(investigationId));
  }
};
