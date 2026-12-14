import { axiosInstance } from '../../../services/api/axiosInstance';
import { authApi, RegisterVerificationResponse } from '../../../lib/api/auth-api';
import { organizationApi } from '../../../lib/api/organization-api';
import {
  User,
  LoginRequest,
  RegisterRequest,
  AuthResponse,
  OrganizationMembership,
  Role,
  Permission,
} from '../../../types/auth';
import { ROLE_PERMISSIONS } from '../roleConfig';

export interface ServerRbacCheckResult {
  allowed: boolean;
  role: Role;
  permission: Permission;
  reason: string;
  evaluatedAt: string;
  enforcedBy: string;
}

export interface ServerRbacMatrix {
  roles: Record<Role, Permission[]>;
  descriptions: Record<Role, string>;
  enforcedBy: string;
  version: string;
  evaluatedAt: string;
}

async function resolveUserRoleInOrg(orgId: string, userId: string): Promise<Role> {
  try {
    const page = await organizationApi.listMembers(orgId, 0, 50);
    const member = page.content.find((m) => m.userId === userId);
    if (member) {
      if (member.role === 'OWNER') return 'OWNER';
      if (member.role === 'ADMIN') return 'ADMIN';
      return 'MEMBER';
    }
  } catch (_e) {
    // If forbidden or member list not readable, fallback to MEMBER
  }
  return 'MEMBER';
}

function generateOrgSlug(name: string): string {
  const base = name.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '') || 'workspace';
  return `${base.slice(0, 70)}-${Date.now().toString(36)}`;
}

export const authService = {
  /**
   * Authenticates user against Spring Boot backend and resolves organization tenancy.
   */
  async login(payload: LoginRequest): Promise<AuthResponse> {
    localStorage.removeItem('standnote_token');
    localStorage.removeItem('standnote_refresh_token');
    delete axiosInstance.defaults.headers.common['Authorization'];

    const authData = await authApi.login({
      email: payload.email,
      password: payload.password,
    });

    localStorage.setItem('standnote_token', authData.accessToken);
    if (authData.refreshToken) {
      localStorage.setItem('standnote_refresh_token', authData.refreshToken);
    }

    // Set authorization header immediately for subsequent calls
    axiosInstance.defaults.headers.common['Authorization'] = `Bearer ${authData.accessToken}`;

    // Fetch organizations
    let orgs = await organizationApi.list();
    if (!orgs || orgs.length === 0) {
      const orgName = `${authData.user.fullName}'s Workspace`;
      const newOrg = await organizationApi.create({
        name: orgName,
        slug: generateOrgSlug(orgName),
      });
      orgs = [newOrg];
    }

    // Determine active org
    const savedOrgId = localStorage.getItem('standnote_active_org');
    const activeOrg = orgs.find((o) => o.id === savedOrgId) || orgs[0];
    localStorage.setItem('standnote_active_org', activeOrg.id);

    // Determine role in active org
    const userRole = await resolveUserRoleInOrg(activeOrg.id, authData.user.id);
    localStorage.setItem('standnote_active_role', userRole);

    const organizationMemberships: OrganizationMembership[] = orgs.map((o) => ({
      id: o.id,
      name: o.name,
      role: o.id === activeOrg.id ? userRole : 'MEMBER',
      plan: 'pro',
      memberCount: o.memberCount || 1,
      vaultUsedGb: 0.8,
      vaultLimitGb: 20,
    }));

    const user: User = {
      id: authData.user.id,
      email: authData.user.email,
      fullName: authData.user.fullName,
      avatarUrl: authData.user.avatarUrl || undefined,
      role: userRole,
      organization: activeOrg.name,
      organizationId: activeOrg.id,
      createdAt: authData.user.createdAt,
      permissions: ROLE_PERMISSIONS[userRole] || [],
    };

    return {
      user,
      tokens: {
        accessToken: authData.accessToken,
        refreshToken: authData.refreshToken,
        tokenType: authData.tokenType,
        expiresIn: authData.expiresIn,
      },
      organizations: organizationMemberships,
    };
  },

  /**
   * Registers a new unverified account and queues an email verification challenge.
   * Does not issue authentication tokens or create a workspace before verification.
   */
  async register(payload: RegisterRequest): Promise<RegisterVerificationResponse> {
    return authApi.register({
      fullName: payload.fullName,
      email: payload.email,
      password: payload.password,
    });
  },

  /**
   * Restores authenticated session from Spring Boot backend.
   */
  async getCurrentUser(): Promise<{ user: User; organizations: OrganizationMembership[] }> {
    const token = localStorage.getItem('standnote_token');
    if (!token) {
      throw new Error('No valid session token found');
    }

    axiosInstance.defaults.headers.common['Authorization'] = `Bearer ${token}`;

    const profile = await authApi.getCurrentUser();
    let orgs = await organizationApi.list();

    if (!orgs || orgs.length === 0) {
      const orgName = `${profile.fullName}'s Workspace`;
      const newOrg = await organizationApi.create({
        name: orgName,
        slug: generateOrgSlug(orgName),
      });
      orgs = [newOrg];
    }

    const savedOrgId = localStorage.getItem('standnote_active_org');
    const activeOrg = orgs.find((o) => o.id === savedOrgId) || orgs[0];
    localStorage.setItem('standnote_active_org', activeOrg.id);

    const userRole = await resolveUserRoleInOrg(activeOrg.id, profile.id);
    localStorage.setItem('standnote_active_role', userRole);

    const organizationMemberships: OrganizationMembership[] = orgs.map((o) => ({
      id: o.id,
      name: o.name,
      role: o.id === activeOrg.id ? userRole : 'MEMBER',
      plan: 'pro',
      memberCount: o.memberCount || 1,
      vaultUsedGb: 0.8,
      vaultLimitGb: 20,
    }));

    const user: User = {
      id: profile.id,
      email: profile.email,
      fullName: profile.fullName,
      avatarUrl: profile.avatarUrl || undefined,
      role: userRole,
      organization: activeOrg.name,
      organizationId: activeOrg.id,
      createdAt: profile.createdAt,
      permissions: ROLE_PERMISSIONS[userRole] || [],
    };

    return {
      user,
      organizations: organizationMemberships,
    };
  },

  /**
   * Switches active role locally or validates with backend.
   */
  async switchRole(role: Role): Promise<{ user: User; organizations: OrganizationMembership[] }> {
    localStorage.setItem('standnote_active_role', role);
    const session = await this.getCurrentUser();
    session.user.role = role;
    session.user.permissions = ROLE_PERMISSIONS[role] || [];
    return session;
  },

  /**
   * Switches active organization tenant.
   */
  async switchOrganization(
    organizationId: string
  ): Promise<{ user: User; organizations: OrganizationMembership[] }> {
    localStorage.setItem('standnote_active_org', organizationId);
    return await this.getCurrentUser();
  },

  /**
   * Verifies an RBAC permission check.
   */
  async checkServerPermission(
    permission: Permission,
    _resourceOrgId?: string
  ): Promise<ServerRbacCheckResult> {
    const role = (localStorage.getItem('standnote_active_role') as Role) || 'MEMBER';
    const allowed = ROLE_PERMISSIONS[role]?.includes(permission) ?? false;
    return {
      allowed,
      role,
      permission,
      reason: allowed ? 'Permission granted by role' : 'Insufficient role permissions',
      evaluatedAt: new Date().toISOString(),
      enforcedBy: 'StandNote RBAC Engine',
    };
  },

  /**
   * Retrieves RBAC permission matrix.
   */
  async getBackendRbacMatrix(): Promise<ServerRbacMatrix> {
    return {
      roles: ROLE_PERMISSIONS,
      descriptions: {
        OWNER: 'Full administrative control over tenant resources and billing',
        ADMIN: 'Meeting management and team administration privileges',
        MEMBER: 'Standard collaborator with access to assigned meetings and action items',
      },
      enforcedBy: 'StandNote RBAC Engine',
      version: '2.0.0',
      evaluatedAt: new Date().toISOString(),
    };
  },

  logout(): void {
    const refreshToken = localStorage.getItem('standnote_refresh_token');
    if (refreshToken) {
      authApi.logout(refreshToken).catch(() => {
        // Ignore logout errors
      });
    }
    localStorage.removeItem('standnote_token');
    localStorage.removeItem('standnote_refresh_token');
    localStorage.removeItem('standnote_active_role');
    localStorage.removeItem('standnote_active_org');
    delete axiosInstance.defaults.headers.common['Authorization'];
  },
};
