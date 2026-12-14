export type Role = 'OWNER' | 'ADMIN' | 'MEMBER';

export type Permission =
  | 'organization:read'
  | 'organization:update'
  | 'organization:delete'
  | 'organization:manage_members'
  | 'organization:manage_admins'
  | 'organization:manage_billing'
  | 'meetings:read'
  | 'meetings:create'
  | 'meetings:update'
  | 'meetings:delete'
  | 'meetings:read_all'
  | 'transcripts:read'
  | 'summaries:read'
  | 'action_items:read'
  | 'action_items:update'
  | 'analytics:read'
  | 'analytics:read_all'
  | 'settings:manage';

export type AuthBootstrapStatus = 'INITIALIZING' | 'AUTHENTICATED' | 'UNAUTHENTICATED' | 'ERROR';

export interface OrganizationMembership {
  id: string;
  name: string;
  role: Role;
  plan: 'starter' | 'pro' | 'enterprise';
  memberCount: number;
  vaultUsedGb: number;
  vaultLimitGb: number;
}

export interface User {
  id: string;
  email: string;
  fullName: string;
  avatarUrl?: string;
  role: Role;
  organization: string;
  organizationId: string;
  createdAt: string;
  permissions?: Permission[];
}

export interface AuthTokens {
  accessToken: string;
  refreshToken?: string;
  tokenType: string;
  expiresIn?: number;
}

export interface LoginRequest {
  email: string;
  password?: string;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  password?: string;
  organization: string;
  // NOTE: Role is strictly NOT included in RegisterRequest as security requirement
}

export interface AuthResponse {
  user: User;
  tokens: AuthTokens;
  organizations?: OrganizationMembership[];
}
