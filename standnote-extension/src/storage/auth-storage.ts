import { STORAGE_KEYS } from '../constants/config';
import { AuthSession } from '../types/auth';

/**
 * Persists extension authentication state in chrome.storage.local.
 *
 * Security note: chrome.storage.local is isolated from web pages and untrusted
 * content scripts (when content scripts do not read these keys), but Chrome does
 * not provide hardware-backed encryption at rest for extension storage.
 * Passwords are never stored; only short-lived access tokens and rotatable
 * refresh tokens are persisted.
 */
export const authStorage = {
  async getSession(): Promise<AuthSession | null> {
    if (typeof chrome !== 'undefined' && chrome.storage?.local) {
      const result = await chrome.storage.local.get(STORAGE_KEYS.AUTH_SESSION);
      return (result[STORAGE_KEYS.AUTH_SESSION] as AuthSession | undefined) ?? null;
    }
    return null;
  },

  async setSession(session: AuthSession): Promise<void> {
    if (typeof chrome !== 'undefined' && chrome.storage?.local) {
      await chrome.storage.local.set({ [STORAGE_KEYS.AUTH_SESSION]: session });
    }
  },

  async getActiveOrgId(): Promise<string | null> {
    if (typeof chrome !== 'undefined' && chrome.storage?.local) {
      const result = await chrome.storage.local.get(STORAGE_KEYS.ACTIVE_ORG_ID);
      return (result[STORAGE_KEYS.ACTIVE_ORG_ID] as string | undefined) ?? null;
    }
    return null;
  },

  async setActiveOrgId(orgId: string): Promise<void> {
    if (typeof chrome !== 'undefined' && chrome.storage?.local) {
      await chrome.storage.local.set({ [STORAGE_KEYS.ACTIVE_ORG_ID]: orgId });
    }
  },

  async clearAll(): Promise<void> {
    if (typeof chrome !== 'undefined' && chrome.storage?.local) {
      await chrome.storage.local.remove([
        STORAGE_KEYS.AUTH_SESSION,
        STORAGE_KEYS.ACTIVE_ORG_ID,
      ]);
    }
  },
};
