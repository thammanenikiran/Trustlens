/**
 * TrustLens Client-Side Input & Security Validation
 */

import { APP_CONFIG } from '../config/app-config.js';

export const Validation = {
  /**
   * Validate Email Format
   */
  isValidEmail(email) {
    if (!email || typeof email !== 'string') return false;
    const emailRegex = /^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.[a-zA-Z]{2,}$/;
    return emailRegex.test(email.trim());
  },

  /**
   * Evaluate Password Strength
   * Returns: { score: 0-4, label: 'Weak'|'Fair'|'Good'|'Strong', valid: boolean, errors: string[] }
   */
  evaluatePasswordStrength(password) {
    if (!password) {
      return { score: 0, label: 'Empty', valid: false, errors: ['Password is required'] };
    }

    const errors = [];
    let score = 0;

    if (password.length >= 8) score++;
    else errors.push('Must be at least 8 characters long');

    if (/[A-Z]/.test(password)) score++;
    else errors.push('Must include at least one uppercase letter');

    if (/[0-9]/.test(password)) score++;
    else errors.push('Must include at least one number');

    if (/[^A-Za-z0-9]/.test(password)) score++;
    else errors.push('Must include at least one special character');

    if (password.length >= 12 && score === 4) {
      score = 4;
    }

    const labels = ['Weak', 'Weak', 'Fair', 'Good', 'Strong'];
    return {
      score,
      label: labels[score] || 'Weak',
      valid: score >= 3 && password.length >= 8,
      errors
    };
  },

  /**
   * Validate Web URL for security
   * Must begin with http:// or https://. Never allow javascript: or data:
   */
  isValidHttpUrl(urlString) {
    if (!urlString || typeof urlString !== 'string') return false;
    try {
      const url = new URL(urlString.trim());
      return url.protocol === 'http:' || url.protocol === 'https:';
    } catch (_) {
      return false;
    }
  },

  /**
   * Validate Uploaded File
   */
  validateFile(file, category = 'image') {
    if (!file) {
      return { valid: false, error: 'No file selected.' };
    }

    const allowedTypes = APP_CONFIG.allowedMimeTypes[category];
    if (allowedTypes && !allowedTypes.includes(file.type)) {
      // If MIME is missing on some OS, check extension
      const ext = '.' + file.name.split('.').pop().toLowerCase();
      const validExtension = (category === 'image' && ['.jpg', '.jpeg', '.png', '.webp', '.tiff', '.heic'].includes(ext))
        || (category === 'video' && ['.mp4', '.webm', '.mov', '.mkv'].includes(ext))
        || (category === 'document' && ['.pdf', '.docx', '.png', '.jpg', '.jpeg'].includes(ext));

      if (!validExtension) {
        return {
          valid: false,
          error: `Invalid file format for ${category} investigation. Supported formats: ${allowedTypes.join(', ')}`
        };
      }
    }

    let maxSize = APP_CONFIG.maxFileSizeImage;
    if (category === 'video') maxSize = APP_CONFIG.maxFileSizeVideo;
    if (category === 'document') maxSize = APP_CONFIG.maxFileSizeDocument;

    if (file.size > maxSize) {
      const sizeMB = Math.round(maxSize / (1024 * 1024));
      return {
        valid: false,
        error: `File size exceeds the allowable limit of ${sizeMB} MB.`
      };
    }

    return { valid: true, error: null };
  },

  /**
   * Format bytes to readable size
   */
  formatBytes(bytes, decimals = 2) {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const dm = decimals < 0 ? 0 : decimals;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(dm)) + ' ' + sizes[i];
  }
};
