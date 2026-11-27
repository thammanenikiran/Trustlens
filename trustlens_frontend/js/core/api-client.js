/**
 * TrustLens Centralized API Client
 * Built for Java 21 / Spring Boot 3.x REST API
 * Strictly enforces: Real responses only, no mock data, no localStorage tokens
 */

import { APP_CONFIG } from '../config/app-config.js';
import { AppError, handleApiError, getErrorMessageForStatus } from './error-handler.js';

class ApiClient {
  constructor() {
    this.baseUrl = APP_CONFIG.apiBaseUrl;
    this.timeoutMs = APP_CONFIG.requestTimeoutMs;
    this.cachedCsrfToken = null;
    this._csrfPromise = null;
  }

  /**
   * Read CSRF token from document.cookie if available, otherwise cached token
   */
  getCsrfToken() {
    const match = document.cookie.match(new RegExp('(^|;\\s*)XSRF-TOKEN=([^;]*)'));
    if (match) {
      return decodeURIComponent(match[2]);
    }
    return this.cachedCsrfToken;
  }

  /**
   * Fetch CSRF token from Spring Boot backend if not present
   */
  async ensureCsrfToken() {
    const existing = this.getCsrfToken();
    if (existing) return existing;

    if (!this._csrfPromise) {
      this._csrfPromise = (async () => {
        try {
          const url = this.baseUrl.startsWith('http')
            ? `${this.baseUrl}/auth/csrf`
            : `${this.baseUrl}/auth/csrf`;
          const res = await fetch(url, { credentials: 'include' });
          if (res.ok) {
            const json = await res.json();
            const token = json?.data?.token || json?.token;
            if (token) {
              this.cachedCsrfToken = token;
              return token;
            }
          }
        } catch (_) {
          // Continue if CSRF fetch fails (e.g. backend offline)
        } finally {
          this._csrfPromise = null;
        }
        return this.getCsrfToken();
      })();
    }
    return await this._csrfPromise;
  }

  /**
   * Generic request handler with timeout, CSRF injection, and ApiResponse unwrapping
   */
  async request(endpoint, options = {}) {
    const isFullUrl = endpoint.startsWith('http://') || endpoint.startsWith('https://');
    let url = isFullUrl ? endpoint : `${this.baseUrl}${endpoint.startsWith('/') ? endpoint : '/' + endpoint}`;
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), options.timeoutMs || this.timeoutMs);

    const headers = new Headers(options.headers || {});
    const method = (options.method || 'GET').toUpperCase();

    // Inject CSRF token for mutating HTTP verbs
    if (['POST', 'PUT', 'DELETE', 'PATCH'].includes(method)) {
      let csrfToken = this.getCsrfToken();
      if (!csrfToken && !endpoint.includes('/auth/login') && !endpoint.includes('/auth/register')) {
        csrfToken = await this.ensureCsrfToken();
      }
      if (csrfToken) {
        headers.set(APP_CONFIG.csrfHeaderName || 'X-XSRF-TOKEN', csrfToken);
        headers.set('X-CSRF-TOKEN', csrfToken);
      }
    }

    // Set Content-Type to application/json only when not sending FormData
    if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }

    if (!headers.has('Accept')) {
      headers.set('Accept', 'application/json');
    }

    const fetchConfig = {
      ...options,
      headers,
      signal: options.signal || controller.signal,
      credentials: 'include' // Always send cookies for session authentication
    };

    try {
      const response = await fetch(url, fetchConfig);
      clearTimeout(timeoutId);

      // Handle non-2xx responses
      if (!response.ok) {
        let serverError = null;
        try {
          const contentType = response.headers.get('content-type');
          if (contentType && contentType.includes('application/json')) {
            serverError = await response.json();
          } else {
            serverError = { message: await response.text() };
          }
        } catch (_) {
          serverError = { message: response.statusText };
        }

        const message = getErrorMessageForStatus(
          response.status,
          serverError?.message || serverError?.error
        );

        throw new AppError(
          message,
          serverError?.code || `HTTP_${response.status}`,
          response.status,
          serverError?.details || null
        );
      }

      // 204 No Content
      if (response.status === 204) {
        return null;
      }

      // Handle JSON response
      const contentType = response.headers.get('content-type');
      if (contentType && contentType.includes('application/json')) {
        const json = await response.json();

        // Handle standard Spring Boot ApiResponse envelope: { success, message, data, correlationId }
        if (json && typeof json === 'object' && 'success' in json && 'data' in json) {
          const payload = json.data !== null && json.data !== undefined ? json.data : json;
          
          // Spring Boot PageResponse envelope compatibility: alias `items` = `content`
          if (payload && typeof payload === 'object' && Array.isArray(payload.content) && !('items' in payload)) {
            payload.items = payload.content;
          }

          // Preserve message/success flags on payload if it is an object
          if (payload && typeof payload === 'object' && !Array.isArray(payload)) {
            if (!('message' in payload) && json.message) payload.message = json.message;
            if (!('success' in payload)) payload.success = json.success;
          }

          return payload;
        }

        return json;
      }

      // Return Blob for downloads/binary files
      return await response.blob();
    } catch (err) {
      clearTimeout(timeoutId);
      throw handleApiError(err);
    }
  }

  get(endpoint, queryParams = null, options = {}) {
    let url = endpoint;
    if (queryParams) {
      const searchParams = new URLSearchParams();
      Object.entries(queryParams).forEach(([key, val]) => {
        if (val !== undefined && val !== null && val !== '') {
          searchParams.append(key, val);
        }
      });
      const queryString = searchParams.toString();
      if (queryString) {
        url += (url.includes('?') ? '&' : '?') + queryString;
      }
    }
    return this.request(url, { ...options, method: 'GET' });
  }

  post(endpoint, body, options = {}) {
    return this.request(endpoint, {
      ...options,
      method: 'POST',
      body: body instanceof FormData ? body : JSON.stringify(body)
    });
  }

  put(endpoint, body, options = {}) {
    return this.request(endpoint, {
      ...options,
      method: 'PUT',
      body: body instanceof FormData ? body : JSON.stringify(body)
    });
  }

  patch(endpoint, body, options = {}) {
    return this.request(endpoint, {
      ...options,
      method: 'PATCH',
      body: body instanceof FormData ? body : (body !== undefined ? JSON.stringify(body) : undefined)
    });
  }

  delete(endpoint, options = {}) {
    return this.request(endpoint, { ...options, method: 'DELETE' });
  }

  /**
   * Upload helper with XMLHttpRequest for fine-grained progress events
   */
  uploadWithProgress(endpoint, formData, onProgress = null) {
    return new Promise(async (resolve, reject) => {
      const isFullUrl = endpoint.startsWith('http://') || endpoint.startsWith('https://');
      const url = isFullUrl ? endpoint : `${this.baseUrl}${endpoint.startsWith('/') ? endpoint : '/' + endpoint}`;
      const xhr = new XMLHttpRequest();

      let csrfToken = this.getCsrfToken();
      if (!csrfToken) {
        csrfToken = await this.ensureCsrfToken();
      }

      xhr.open('POST', url, true);
      xhr.withCredentials = true;

      if (csrfToken) {
        xhr.setRequestHeader(APP_CONFIG.csrfHeaderName || 'X-XSRF-TOKEN', csrfToken);
        xhr.setRequestHeader('X-CSRF-TOKEN', csrfToken);
      }
      xhr.setRequestHeader('Accept', 'application/json');

      if (onProgress && xhr.upload) {
        xhr.upload.onprogress = (evt) => {
          if (evt.lengthComputable) {
            const percentComplete = Math.round((evt.loaded / evt.total) * 100);
            onProgress(percentComplete, evt.loaded, evt.total);
          }
        };
      }

      xhr.onload = () => {
        let json = null;
        try {
          json = JSON.parse(xhr.responseText);
        } catch (_) {}

        if (xhr.status >= 200 && xhr.status < 300) {
          if (json && typeof json === 'object' && 'data' in json) {
            resolve(json.data);
          } else {
            resolve(json || xhr.responseText);
          }
        } else {
          const message = getErrorMessageForStatus(
            xhr.status,
            json?.message || json?.error || xhr.statusText
          );
          reject(new AppError(message, json?.code || `HTTP_${xhr.status}`, xhr.status, json?.details));
        }
      };

      xhr.onerror = () => {
        reject(handleApiError(new Error('Network failure during file upload.')));
      };

      xhr.ontimeout = () => {
        reject(new AppError('File upload timed out.', 'TIMEOUT', 408));
      };

      xhr.send(formData);
    });
  }
}

export const apiClient = new ApiClient();
