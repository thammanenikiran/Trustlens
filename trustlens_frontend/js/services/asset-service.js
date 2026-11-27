/**
 * TrustLens Asset & Registry Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const AssetService = {
  async createAsset(formData) {
    return await apiClient.post(API_ENDPOINTS.ASSETS.CREATE, formData);
  },

  async getAssetById(id) {
    return await apiClient.get(API_ENDPOINTS.ASSETS.GET_BY_ID(id));
  },

  async listAssets(params = {}) {
    return await apiClient.get(API_ENDPOINTS.ASSETS.BASE, params);
  },

  async getAssetVersions(id) {
    return await apiClient.get(API_ENDPOINTS.ASSETS.VERSIONS(id));
  }
};
