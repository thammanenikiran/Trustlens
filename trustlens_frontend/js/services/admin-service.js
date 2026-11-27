/**
 * TrustLens Administration Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const AdminService = {
  async listUsers(params = {}) {
    return await apiClient.get(API_ENDPOINTS.ADMIN.USERS, params);
  },

  async suspendUser(userId, reason = '') {
    return await apiClient.post(`/admin/users/${userId}/suspend`, { reason });
  },

  async listIssuers(params = {}) {
    return await apiClient.get(API_ENDPOINTS.ADMIN.ISSUERS, params);
  },

  async approveIssuer(id) {
    return await apiClient.post(API_ENDPOINTS.ADMIN.ISSUER_APPROVE(id), {});
  },

  async rejectIssuer(id, reason = '') {
    return await apiClient.post(API_ENDPOINTS.ADMIN.ISSUER_REJECT(id), { reason });
  },

  async getAuditLogs(params = {}) {
    return await apiClient.get(API_ENDPOINTS.ADMIN.AUDIT_LOGS, params);
  },

  async getSystemHealth() {
    return await apiClient.get(API_ENDPOINTS.ADMIN.SYSTEM_HEALTH);
  },

  async getAiModels() {
    return await apiClient.get(API_ENDPOINTS.ADMIN.AI_MODELS);
  },

  async getIntegrations() {
    return await apiClient.get(API_ENDPOINTS.ADMIN.INTEGRATIONS);
  },

  async updateSettings(settings) {
    return await apiClient.put(API_ENDPOINTS.ADMIN.SETTINGS, settings);
  }
};
