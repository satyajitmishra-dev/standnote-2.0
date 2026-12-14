export const API_BASE_URL =
  (import.meta.env.VITE_API_BASE_URL as string | undefined) || 'http://localhost:8080/api/v1';

export const WEB_APP_URL =
  (import.meta.env.VITE_WEB_APP_URL as string | undefined) || 'http://localhost:3000';

export const STORAGE_KEYS = {
  AUTH_SESSION: 'standnote_ext_auth_session',
  ACTIVE_ORG_ID: 'standnote_ext_active_org_id',
} as const;
