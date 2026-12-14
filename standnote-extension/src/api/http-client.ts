import { API_BASE_URL } from '../constants/config';
import { authStorage } from '../storage/auth-storage';
import { AuthResponse, AuthSession } from '../types/auth';

export class ApiClientError extends Error {
  status: number;
  errorCode?: string;

  constructor(message: string, status: number, errorCode?: string) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.errorCode = errorCode;
  }
}

const EXPIRY_BUFFER_MS = 30_000;

let inFlightRefresh: Promise<string | null> | null = null;
let sessionExpiredHandler: (() => void) | null = null;

export function onSessionExpired(handler: () => void): () => void {
  sessionExpiredHandler = handler;
  return () => {
    if (sessionExpiredHandler === handler) {
      sessionExpiredHandler = null;
    }
  };
}

function toSafeErrorMessage(status: number, data: unknown): string {
  const record = (typeof data === 'object' && data !== null ? data : {}) as Record<string, unknown>;
  const rawMessage = typeof record.message === 'string' ? record.message : '';

  if (status === 401) {
    return rawMessage && !rawMessage.includes('Exception')
      ? rawMessage
      : 'Your session has expired. Please sign in again.';
  }
  if (status === 403) {
    return 'You do not have permission to perform this action.';
  }
  if (status === 429) {
    return 'Too many requests. Please wait a moment and try again.';
  }
  if (status >= 500) {
    return 'StandNote server is temporarily unavailable. Please try again.';
  }
  if (rawMessage && !rawMessage.includes('Exception') && !rawMessage.includes('SQL')) {
    return rawMessage;
  }
  return 'Request could not be completed. Please try again.';
}

async function performTokenRefresh(): Promise<string | null> {
  const session = await authStorage.getSession();
  if (!session?.refreshToken) {
    return null;
  }

  try {
    const res = await fetch(`${API_BASE_URL}/auth/refresh`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
      },
      body: JSON.stringify({ refreshToken: session.refreshToken }),
    });

    if (!res.ok) {
      await authStorage.clearAll();
      sessionExpiredHandler?.();
      return null;
    }

    const data = (await res.json()) as AuthResponse;
    const updatedSession: AuthSession = {
      accessToken: data.accessToken,
      refreshToken: data.refreshToken,
      expiresAt: Date.now() + data.expiresIn * 1000,
      user: data.user,
    };
    await authStorage.setSession(updatedSession);
    return updatedSession.accessToken;
  } catch {
    return null;
  }
}

/**
 * Single-flight refresh lock prevents concurrent refresh-token rotation requests,
 * which would otherwise trigger backend token-family revocation.
 */
export async function refreshAccessTokenSingleFlight(): Promise<string | null> {
  if (!inFlightRefresh) {
    inFlightRefresh = performTokenRefresh().finally(() => {
      inFlightRefresh = null;
    });
  }
  return inFlightRefresh;
}

async function getValidAccessToken(): Promise<string | null> {
  const session = await authStorage.getSession();
  if (!session) {
    return null;
  }
  if (Date.now() + EXPIRY_BUFFER_MS >= session.expiresAt) {
    return refreshAccessTokenSingleFlight();
  }
  return session.accessToken;
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit & { skipAuth?: boolean } = {}
): Promise<T> {
  const { skipAuth = false, headers, ...rest } = options;

  const buildHeaders = async (overrideToken?: string | null): Promise<Headers> => {
    const reqHeaders = new Headers(headers);
    if (!reqHeaders.has('Accept')) {
      reqHeaders.set('Accept', 'application/json');
    }
    if (rest.body && !(rest.body instanceof FormData) && !reqHeaders.has('Content-Type')) {
      reqHeaders.set('Content-Type', 'application/json');
    }
    if (!skipAuth) {
      const token = overrideToken ?? (await getValidAccessToken());
      if (token) {
        reqHeaders.set('Authorization', `Bearer ${token}`);
      }
    }
    return reqHeaders;
  };

  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...rest,
      headers: await buildHeaders(),
    });
  } catch {
    throw new ApiClientError(
      'Unable to reach StandNote server. Check your connection.',
      0,
      'NETWORK_ERROR'
    );
  }

  if (response.status === 401 && !skipAuth) {
    const newToken = await refreshAccessTokenSingleFlight();
    if (newToken) {
      try {
        response = await fetch(`${API_BASE_URL}${path}`, {
          ...rest,
          headers: await buildHeaders(newToken),
        });
      } catch {
        throw new ApiClientError(
          'Unable to reach StandNote server. Check your connection.',
          0,
          'NETWORK_ERROR'
        );
      }
    }
  }

  const contentType = response.headers.get('content-type') || '';
  const data = contentType.includes('application/json')
    ? await response.json().catch(() => null)
    : null;

  if (!response.ok) {
    if (response.status === 401 && !skipAuth) {
      await authStorage.clearAll();
      sessionExpiredHandler?.();
    }
    const errorCode =
      typeof data === 'object' && data !== null && typeof (data as Record<string, unknown>).errorCode === 'string'
        ? ((data as Record<string, unknown>).errorCode as string)
        : undefined;
    throw new ApiClientError(toSafeErrorMessage(response.status, data), response.status, errorCode);
  }

  return data as T;
}
