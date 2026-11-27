/**
 * TrustLens Provenance Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const ProvenanceService = {
  async getProvenanceGraph(assetId) {
    return await apiClient.get(API_ENDPOINTS.ASSETS.PROVENANCE(assetId));
  }
};
