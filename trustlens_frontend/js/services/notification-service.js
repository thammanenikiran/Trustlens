/**
 * TrustLens Notification Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const NotificationService = {
  async getNotifications(params = {}) {
    return await apiClient.get(API_ENDPOINTS.NOTIFICATIONS.BASE, params);
  },

  async markAsRead(id) {
    return await apiClient.post(API_ENDPOINTS.NOTIFICATIONS.MARK_READ(id), {});
  }
};
