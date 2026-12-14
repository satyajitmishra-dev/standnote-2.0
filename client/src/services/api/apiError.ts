export interface NormalizedApiError {
  message: string;
  statusCode?: number;
  code?: string;
  errorCode?: string;
  fieldErrors?: Record<string, string>;
  details?: Record<string, any>;
  upgradeAvailable?: boolean;
  recommendedPlan?: string;
  actionUrl?: string;
  isNetworkError: boolean;
  isBackendUnreachable: boolean;
}

export class ApiError extends Error {
  statusCode?: number;
  code?: string;
  errorCode?: string;
  fieldErrors?: Record<string, string>;
  details?: Record<string, any>;
  upgradeAvailable?: boolean;
  recommendedPlan?: string;
  actionUrl?: string;
  isNetworkError: boolean;
  isBackendUnreachable: boolean;

  constructor(normalized: NormalizedApiError) {
    super(normalized.message);
    this.name = 'ApiError';
    this.statusCode = normalized.statusCode;
    this.code = normalized.code;
    this.errorCode = normalized.errorCode;
    this.fieldErrors = normalized.fieldErrors;
    this.details = normalized.details;
    this.upgradeAvailable = normalized.upgradeAvailable;
    this.recommendedPlan = normalized.recommendedPlan;
    this.actionUrl = normalized.actionUrl;
    this.isNetworkError = normalized.isNetworkError;
    this.isBackendUnreachable = normalized.isBackendUnreachable;
  }
}

export const normalizeError = (error: any): NormalizedApiError => {
  if (error?.isAxiosError) {
    if (!error.response) {
      return {
        message: 'Unable to connect to the server. Please check your connection.',
        statusCode: 0,
        code: error.code || 'ERR_NETWORK',
        errorCode: 'NETWORK_ERROR',
        isNetworkError: true,
        isBackendUnreachable: true,
      };
    }

    const data = error.response.data;
    const statusCode = error.response.status;
    const errorCode = data?.errorCode || data?.code || `HTTP_${statusCode}`;
    const fieldErrors = (data?.fieldErrors && typeof data.fieldErrors === 'object') ? data.fieldErrors : undefined;

    let message =
      (typeof data === 'string' && data) ||
      data?.message ||
      data?.error;

    if (statusCode === 409 && (errorCode === 'EMAIL_ALREADY_EXISTS' || !message)) {
      message = data?.message || 'An account with this email already exists. Please log in or use another email.';
    } else if (statusCode === 400 && !message) {
      message = 'Please correct the highlighted fields.';
    } else if (statusCode === 401 && !message) {
      message = 'Invalid email or password.';
    } else if (statusCode === 429) {
      message = 'Too many requests. Please slow down and try again later.';
    } else if (statusCode >= 500) {
      message = 'Something went wrong. Please try again later.';
    } else if (!message) {
      message = `Request failed with status ${statusCode}`;
    }

    // Safety: never show raw stack trace or internal database/Hibernate error
    if (statusCode >= 500 && (typeof message === 'string' && (message.includes('Exception') || message.includes('SQL') || message.includes('internal error')))) {
      message = 'Something went wrong. Please try again later.';
    }

    return {
      message,
      statusCode,
      code: errorCode,
      errorCode,
      fieldErrors,
      details: data?.details,
      upgradeAvailable: data?.upgradeAvailable,
      recommendedPlan: data?.recommendedPlan,
      actionUrl: data?.actionUrl,
      isNetworkError: false,
      isBackendUnreachable: false,
    };
  }

  return {
    message: error?.message || 'An unexpected error occurred.',
    isNetworkError: false,
    isBackendUnreachable: false,
  };
};
