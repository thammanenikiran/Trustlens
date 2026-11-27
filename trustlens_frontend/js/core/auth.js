/**
 * TrustLens Authentication Services
 * Submits genuine requests to the Spring Boot backend
 * Strictly does not simulate successful authentication
 */

import { apiClient } from './api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';
import { sessionManager } from './session.js';

export const AuthService = {
  /**
   * Authenticate user with credentials
   */
  async login(email, password, rememberMe = false) {
    const payload = { email, password };
    const response = await apiClient.post(API_ENDPOINTS.AUTH.LOGIN, payload);
    
    // Normalize role string on response object
    if (response) {
      if (!response.role && Array.isArray(response.roles)) {
        if (response.roles.includes('ROLE_ADMIN')) response.role = 'ADMIN';
        else if (response.roles.includes('ROLE_ISSUER')) response.role = 'ISSUER';
        else response.role = 'USER';
      }
    }

    // Refresh session state upon successful login
    await sessionManager.checkSession();
    return response;
  },

  /**
   * Register new account with Spring Boot /api/v1/auth/register
   */
  async register(registrationData) {
    let { name, firstName, lastName, email, password } = registrationData;
    if (!firstName && name) {
      const parts = name.trim().split(/\s+/);
      firstName = parts[0] || 'User';
      lastName = parts.slice(1).join(' ') || 'User';
    }

    const payload = {
      email,
      password,
      firstName: firstName || 'User',
      lastName: lastName || 'User'
    };

    return await apiClient.post(API_ENDPOINTS.AUTH.REGISTER, payload);
  },

  /**
   * Request password reset instructions
   */
  async forgotPassword(email) {
    return await apiClient.post(API_ENDPOINTS.AUTH.FORGOT_PASSWORD, { email });
  },

  /**
   * Reset password with reset token
   */
  async resetPassword(token, newPassword) {
    return await apiClient.post(API_ENDPOINTS.AUTH.RESET_PASSWORD, { token, newPassword });
  },

  /**
   * Verify email address
   */
  async verifyEmail(token) {
    return await apiClient.post(API_ENDPOINTS.AUTH.VERIFY_EMAIL, { token });
  },

  /**
   * Resend verification email
   */
  async resendVerification(email) {
    return await apiClient.post(API_ENDPOINTS.AUTH.RESEND_VERIFICATION, { email });
  },

  /**
   * Get current authenticated user profile
   */
  async getCurrentUser() {
    return await apiClient.get(API_ENDPOINTS.AUTH.ME);
  },

  /**
   * Terminate user session
   */
  async logout() {
    return await sessionManager.logout();
  }
};
