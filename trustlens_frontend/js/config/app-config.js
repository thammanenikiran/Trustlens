/**
 * TrustLens Application Configuration
 */

export const APP_CONFIG = {
  appName: 'TrustLens',
  appTitle: 'TrustLens – Multimodal Digital Content Authentication and Provenance Verification',
  tagline: 'Trace the Origin. Verify the Evidence. Establish Trust.',
  researchConcept: 'Provenance Not Detection',
  version: '1.0.0-rc1',

  // API Base URL - Configurable for Spring Boot backend
  apiBaseUrl: window.__TRUSTLENS_API_URL__ || '/api/v1',
  requestTimeoutMs: 30000,

  // File Upload Limits
  maxFileSizeImage: 50 * 1024 * 1024,      // 50MB
  maxFileSizeVideo: 500 * 1024 * 1024,     // 500MB
  maxFileSizeDocument: 50 * 1024 * 1024,   // 50MB

  allowedMimeTypes: {
    image: ['image/jpeg', 'image/png', 'image/webp', 'image/tiff', 'image/heic'],
    video: ['video/mp4', 'video/webm', 'video/quicktime', 'video/x-matroska'],
    document: [
      'application/pdf',
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
      'image/jpeg',
      'image/png'
    ]
  },

  // Security
  csrfHeaderName: 'X-XSRF-TOKEN',
  sessionCheckIntervalMs: 60000
};
