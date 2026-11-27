/**
 * TrustLens Session & State Management
 * Works in tandem with Spring Boot HttpOnly cookie sessions
 * Never stores authentication tokens in localStorage
 */

import { apiClient } from './api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

class SessionManager {
  constructor() {
    this.currentUser = null;
    this.isAuthenticated = false;
    this.listeners = [];
    this.hasInitialized = false;
  }

  /**
   * Subscribe to session state changes
   */
  subscribe(callback) {
    this.listeners.push(callback);
    return () => {
      this.listeners = this.listeners.filter(cb => cb !== callback);
    };
  }

  notify() {
    this.listeners.forEach(cb => {
      try {
        cb({
          isAuthenticated: this.isAuthenticated,
          user: this.currentUser
        });
      } catch (e) {
        console.error('Session notification error:', e);
      }
    });
  }

  /**
   * Check current session against Spring Boot /api/v1/auth/me
   */
  async checkSession() {
    try {
      const userData = await apiClient.get(API_ENDPOINTS.AUTH.ME);
      if (userData && (userData.id || userData.email)) {
        // Normalize role and roles array for frontend role-based routing
        if (!userData.role && Array.isArray(userData.roles) && userData.roles.length > 0) {
          if (userData.roles.includes('ROLE_ADMIN')) userData.role = 'ADMIN';
          else if (userData.roles.includes('ROLE_ISSUER')) userData.role = 'ISSUER';
          else userData.role = 'USER';
        } else if (!userData.role) {
          userData.role = 'USER';
        }

        this.currentUser = userData;
        this.isAuthenticated = true;
      } else {
        this.currentUser = null;
        this.isAuthenticated = false;
      }
    } catch (err) {
      this.currentUser = null;
      this.isAuthenticated = false;
    } finally {
      this.hasInitialized = true;
      this.notify();
    }
    return this.isAuthenticated;
  }

  getUser() {
    return this.currentUser;
  }

  isLoggedIn() {
    return this.isAuthenticated;
  }

  isAdmin() {
    if (!this.currentUser) return false;
    return this.currentUser.role === 'ADMIN' || this.currentUser.roles?.includes('ROLE_ADMIN');
  }

  isIssuer() {
    if (!this.currentUser) return false;
    return this.currentUser.role === 'ISSUER' || this.currentUser.roles?.includes('ROLE_ISSUER') || this.isAdmin();
  }

  /**
   * Guard a page with authentication and role requirements
   */
  async enforceRouteAccess(requiredRole = null) {
    await this.checkSession();
    if (!this.isAuthenticated) {
      const currentPath = window.location.pathname;
      const redirectParam = encodeURIComponent(currentPath + window.location.search);
      window.location.href = `/pages/auth/login.html?redirect=${redirectParam}`;
      return false;
    }

    if (requiredRole === 'ADMIN' && !this.isAdmin()) {
      window.location.href = '/pages/auth/unauthorized.html';
      return false;
    }

    if (requiredRole === 'ISSUER' && !this.isIssuer()) {
      window.location.href = '/pages/auth/unauthorized.html';
      return false;
    }

    return true;
  }

  /**
   * Terminate session via backend
   */
  async logout() {
    try {
      await apiClient.post(API_ENDPOINTS.AUTH.LOGOUT, {});
    } catch (_) {
      // Proceed with local state clearing even if network fails
    } finally {
      this.currentUser = null;
      this.isAuthenticated = false;
      this.notify();
    }
  }
}

export const sessionManager = new SessionManager();
