import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { normalizeError, ApiError } from './apiError';

const configuredUrl = import.meta.env.VITE_API_BASE_URL as string | undefined;

// Connect to Spring Boot REST API
export const API_BASE_URL = configuredUrl || 'http://localhost:8080/api/v1';

export const axiosInstance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 45000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

let isRefreshing = false;
let failedQueue: Array<{
  resolve: (value?: unknown) => void;
  reject: (reason?: unknown) => void;
}> = [];

const processQueue = (error: any = null) => {
  failedQueue.forEach((prom) => {
    if (error) {
      prom.reject(error);
    } else {
      prom.resolve();
    }
  });
  failedQueue = [];
};

const PUBLIC_ENDPOINT_PREFIXES = [
  '/auth/login',
  '/auth/register',
  '/auth/refresh',
  '/auth/logout',
  '/auth/verify-email/otp',
  '/auth/verify-email/link',
  '/auth/resend-verification',
  '/invitations/preview',
  '/subscriptions/plans',
];

function isPublicEndpoint(url?: string): boolean {
  if (!url) return false;
  const path = url.split('?')[0];
  return PUBLIC_ENDPOINT_PREFIXES.some((prefix) => path.endsWith(prefix) || path.includes(prefix));
}

// Request Interceptor
axiosInstance.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    if (isPublicEndpoint(config.url)) {
      if (config.headers) {
        config.headers.delete('Authorization');
      }
    } else {
      const token = localStorage.getItem('standnote_token');
      if (token && config.headers) {
        config.headers.Authorization = `Bearer ${token}`;
      }
    }
    if (config.data instanceof FormData && config.headers) {
      config.headers.delete('Content-Type');
    }
    return config;
  },
  (error) => {
    return Promise.reject(new ApiError(normalizeError(error)));
  }
);

// Response Interceptor
axiosInstance.interceptors.response.use(
  (response) => {
    // Notify connectivity listener that backend is responding
    window.dispatchEvent(
      new CustomEvent('standnote_backend_status', {
        detail: { isOnline: true, lastPing: Date.now() },
      })
    );
    return response;
  },
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & {
      _retry?: boolean;
    };

    // If network failure / connection refused to Spring Boot
    if (!error.response) {
      window.dispatchEvent(
        new CustomEvent('standnote_backend_status', {
          detail: {
            isOnline: false,
            error: 'Backend offline or unreachable at ' + API_BASE_URL,
            lastPing: Date.now(),
          },
        })
      );
      return Promise.reject(new ApiError(normalizeError(error)));
    }

    // 401 Unauthorized handling (skip token refresh for unauthenticated/public endpoints)
    if (
      error.response.status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !isPublicEndpoint(originalRequest.url)
    ) {
      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          failedQueue.push({ resolve, reject });
        })
          .then(() => axiosInstance(originalRequest))
          .catch((err) => Promise.reject(err));
      }

      originalRequest._retry = true;
      isRefreshing = true;

      const refreshToken = localStorage.getItem('standnote_refresh_token');
      if (refreshToken) {
        try {
          const { data } = await axios.post(`${API_BASE_URL}/auth/refresh`, {
            refreshToken,
          });
          const newToken = data.accessToken || data.token;
          const newRefreshToken = data.refreshToken;
          if (newToken) {
            localStorage.setItem('standnote_token', newToken);
            if (newRefreshToken) {
              localStorage.setItem('standnote_refresh_token', newRefreshToken);
            }
            axiosInstance.defaults.headers.common['Authorization'] = `Bearer ${newToken}`;
            if (originalRequest.headers) {
              originalRequest.headers.Authorization = `Bearer ${newToken}`;
            }
            processQueue();
            return axiosInstance(originalRequest);
          }
        } catch (refreshErr) {
          processQueue(refreshErr);
          localStorage.removeItem('standnote_token');
          localStorage.removeItem('standnote_refresh_token');
          window.dispatchEvent(new CustomEvent('standnote_auth_expired'));
        } finally {
          isRefreshing = false;
        }
      } else {
        localStorage.removeItem('standnote_token');
        isRefreshing = false;
        window.dispatchEvent(new CustomEvent('standnote_auth_expired'));
      }
    }

    // 403 Email Not Verified enforcement: clear stale session and force verification
    if (error.response?.status === 403) {
      const errorCode = (error.response.data as { errorCode?: string } | undefined)?.errorCode;
      if (errorCode === 'EMAIL_NOT_VERIFIED') {
        localStorage.removeItem('standnote_token');
        localStorage.removeItem('standnote_refresh_token');
        window.dispatchEvent(new CustomEvent('standnote_auth_expired'));
      }
    }

    return Promise.reject(new ApiError(normalizeError(error)));
  }
);

/**
 * Creates an AbortController instance for request cancellation
 */
export const createRequestSignal = () => {
  const controller = new AbortController();
  return {
    signal: controller.signal,
    abort: () => controller.abort(),
  };
};
