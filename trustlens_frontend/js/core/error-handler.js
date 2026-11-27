/**
 * TrustLens Application Error Handling
 */

export class AppError extends Error {
  constructor(message, code = 'UNKNOWN_ERROR', status = 0, details = null) {
    super(message);
    this.name = 'AppError';
    this.code = code;
    this.status = status;
    this.details = details;
  }
}

export function handleApiError(error) {
  if (error instanceof AppError) {
    return error;
  }

  // Handle standard browser/network fetch errors
  if (error.name === 'AbortError') {
    return new AppError('The request timed out. Please check your connection and try again.', 'TIMEOUT', 408);
  }

  if (!navigator.onLine) {
    return new AppError('You appear to be offline. Please verify your internet connection.', 'OFFLINE', 0);
  }

  return new AppError(
    error.message || 'Service is currently unavailable. Please verify the backend connection.',
    'NETWORK_OR_UNAVAILABLE',
    error.status || 0,
    error
  );
}

export function getErrorMessageForStatus(status, serverMessage = '') {
  if (serverMessage && typeof serverMessage === 'string' && serverMessage.trim() !== '') {
    return serverMessage;
  }

  switch (status) {
    case 400:
      return 'The request could not be processed due to invalid parameters.';
    case 401:
      return 'Authentication required. Your session may have expired.';
    case 403:
      return 'Access denied. You do not have permission to perform this action.';
    case 404:
      return 'The requested resource or endpoint was not found.';
    case 409:
      return 'Conflict: This record or identifier already exists.';
    case 413:
      return 'The uploaded file exceeds the maximum allowed size limit.';
    case 422:
      return 'Validation failed on the submitted data. Please correct errors and retry.';
    case 429:
      return 'Too many requests. Rate limit reached. Please wait before retrying.';
    case 500:
      return 'Internal server error occurred during processing.';
    case 502:
    case 503:
    case 504:
      return 'Service not connected: The backend analysis services are currently offline or unreachable.';
    default:
      return 'An unexpected error occurred while communicating with the service.';
  }
}
