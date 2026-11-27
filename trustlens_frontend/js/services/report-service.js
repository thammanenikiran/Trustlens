/**
 * TrustLens Report Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const ReportService = {
  async getReport(investigationId) {
    return await apiClient.get(API_ENDPOINTS.REPORTS.BY_INVESTIGATION(investigationId));
  },

  async downloadReport(investigationId, format = 'pdf') {
    return await apiClient.get(API_ENDPOINTS.REPORTS.DOWNLOAD(investigationId, format));
  },

  async listReports(params = {}) {
    return await apiClient.get('/reports', params);
  }
};
