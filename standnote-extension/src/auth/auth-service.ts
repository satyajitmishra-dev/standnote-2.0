import { apiRequest } from '../api/http-client';
import { authStorage } from '../storage/auth-storage';
import {
  AuthResponse,
  AuthSession,
  OrganizationItem,
  PageResponse,
  UserOrganizationDto,
  UserResponse,
} from '../types/auth';

export interface AuthStateSnapshot {
  user: UserResponse;
  organizations: OrganizationItem[];
  activeOrgId: string;
}

async function fetchOrganizations(): Promise<OrganizationItem[]> {
  const page = await apiRequest<PageResponse<UserOrganizationDto> | UserOrganizationDto[]>(
    '/organizations'
  );
  const rawList = Array.isArray(page)
    ? page
    : Array.isArray(page?.content)
      ? page.content
      : [];

  return rawList.map((org) => ({
    id: org.organizationId,
    name: org.name,
    slug: org.slug,
    role: org.role ?? 'MEMBER',
  }));
}

async function resolveActiveOrgId(organizations: OrganizationItem[]): Promise<string> {
  if (organizations.length === 0) {
    return '';
  }
  const saved = await authStorage.getActiveOrgId();
  const matched = organizations.find((org) => org.id === saved) ?? organizations[0];
  await authStorage.setActiveOrgId(matched.id);
  return matched.id;
}

export const authService = {
  async login(email: string, password: string): Promise<AuthStateSnapshot> {
    const authData = await apiRequest<AuthResponse>('/auth/login', {
      method: 'POST',
      skipAuth: true,
      body: JSON.stringify({
        email: email.trim().toLowerCase(),
        password,
      }),
    });

    const session: AuthSession = {
      accessToken: authData.accessToken,
      refreshToken: authData.refreshToken,
      expiresAt: Date.now() + authData.expiresIn * 1000,
      user: authData.user,
    };
    await authStorage.setSession(session);

    const organizations = await fetchOrganizations();
    const activeOrgId = await resolveActiveOrgId(organizations);

    return {
      user: authData.user,
      organizations,
      activeOrgId,
    };
  },

  async restoreSession(): Promise<AuthStateSnapshot | null> {
    const session = await authStorage.getSession();
    if (!session) {
      return null;
    }

    const user = await apiRequest<UserResponse>('/auth/me');
    await authStorage.setSession({
      ...session,
      user,
    });

    const organizations = await fetchOrganizations();
    const activeOrgId = await resolveActiveOrgId(organizations);

    return {
      user,
      organizations,
      activeOrgId,
    };
  },

  async selectOrganization(orgId: string): Promise<void> {
    await authStorage.setActiveOrgId(orgId);
  },

  async logout(): Promise<void> {
    const session = await authStorage.getSession();
    try {
      if (session?.refreshToken) {
        await apiRequest<{ message: string }>('/auth/logout', {
          method: 'POST',
          skipAuth: true,
          body: JSON.stringify({ refreshToken: session.refreshToken }),
        });
      }
    } catch {
      // Always clear local auth state even if server logout fails
    } finally {
      await authStorage.clearAll();
    }
  },
};
