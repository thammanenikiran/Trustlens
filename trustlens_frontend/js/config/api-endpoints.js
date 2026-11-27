/**
 * TrustLens REST API Endpoints Specification
 * Connected directly with Java Spring Boot REST API
 */

export const API_ENDPOINTS = {
  // Authentication & Session
  AUTH: {
    REGISTER: '/auth/register',
    LOGIN: '/auth/login',
    LOGOUT: '/auth/logout',
    ME: '/auth/me',
    CSRF: '/auth/csrf',
    VERIFY_EMAIL: '/auth/verify-email',
    RESEND_VERIFICATION: '/auth/resend-verification',
    FORGOT_PASSWORD: '/auth/forgot-password',
    RESET_PASSWORD: '/auth/reset-password'
  },

  // Content Investigations
  INVESTIGATIONS: {
    BASE: '/investigations',
    CREATE: '/investigations',
    GET_BY_ID: (id) => `/investigations/${id}`,
    GET_STATUS: (id) => `/investigations/${id}/status`,
    GET_RESULTS: (id) => `/investigations/${id}/results`,
    GET_EVIDENCE: (id) => `/investigations/${id}/evidence`,
    DASHBOARD_STATS: '/investigations/dashboard-stats',
    CANCEL: (id) => `/investigations/${id}/cancel`,
    RETRY: (id) => `/investigations/${id}/retry`,
    LIST: '/investigations'
  },

  // Verification Services
  VERIFICATION: {
    HASH: '/verification/hash',
    SIGNATURE: '/verification/signature',
    QR: '/verification/qr',
    COMPARE: '/verification/compare',
    PUBLIC_INSPECT: (id) => `/verification/public/${id}`
  },

  // Source Discovery
  SOURCES: {
    SEARCH: '/sources/search',
    BY_INVESTIGATION: (investigationId) => `/sources/${investigationId}`
  },

  // Registered Assets & Provenance
  ASSETS: {
    BASE: '/assets',
    CREATE: '/assets',
    GET_BY_ID: (id) => `/assets/${id}`,
    DOWNLOAD: (id) => `/assets/${id}/download`,
    VERSIONS: (id) => `/assets/${id}/versions`,
    REGISTRY: '/assets'
  },

  // Provenance Engine
  PROVENANCE: {
    TIMELINE: (assetId) => `/provenance/${assetId}/timeline`,
    GRAPH: (assetId) => `/provenance/${assetId}/graph`,
    VALIDATE: (assetId) => `/provenance/${assetId}/validate`
  },

  // Reports
  REPORTS: {
    BY_INVESTIGATION: (investigationId) => `/reports/${investigationId}`,
    DOWNLOAD: (investigationId, format = 'pdf') => `/reports/${investigationId}/download?format=${format}`
  },

  // Administration Portal
  ADMIN: {
    STATS: '/admin/stats',
    USERS: '/admin/users',
    USER_SUSPEND: (id) => `/admin/users/${id}/suspend`,
    USER_REACTIVATE: (id) => `/admin/users/${id}/reactivate`,
    USER_ROLES: (id) => `/admin/users/${id}/roles`,
    ISSUERS: '/admin/issuers',
    ISSUER_APPROVE: (id) => `/admin/issuers/${id}/approve`,
    ISSUER_REJECT: (id) => `/admin/issuers/${id}/reject`,
    AUDIT_LOGS: '/admin/audit-logs',
    SYSTEM_HEALTH: '/admin/system-health',
    INTEGRATIONS: '/admin/integrations'
  },

  // Notifications
  NOTIFICATIONS: {
    BASE: '/notifications',
    UNREAD_COUNT: '/notifications/unread-count',
    MARK_READ: (id) => `/notifications/${id}/read`,
    READ_ALL: '/notifications/read-all'
  },

  // User Management
  USER: {
    PROFILE: '/users/me',
    UPDATE_PROFILE: '/users/me',
    CHANGE_PASSWORD: '/users/me/change-password',
    ACTIVITY: '/users/me/activity'
  }
};
