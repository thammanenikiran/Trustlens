/**
 * TrustLens AI Assistant Service
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const AssistantService = {
  async askQuestion(message, contextId = null) {
    return await apiClient.post(API_ENDPOINTS.ASSISTANT.CHAT, { message, contextId });
  },

  async getConversationHistory(conversationId) {
    return await apiClient.get(API_ENDPOINTS.ASSISTANT.CONVERSATION(conversationId));
  }
};
