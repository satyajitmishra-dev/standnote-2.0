export type OrganizationRole = 'OWNER' | 'ADMIN' | 'MEMBER' | 'VIEWER';

export interface CreateOrganizationRequest {
  name: string;
  slug?: string;
}

export interface UpdateOrganizationRequest {
  name?: string;
  slug?: string;
}

export interface OrganizationResponse {
  id: string;
  name: string;
  slug: string;
  createdAt: string;
  updatedAt: string;
  deleted: boolean;
  memberCount: number;
}

export interface UserOrganizationResponse {
  organizationId: string;
  name: string;
  slug: string;
  role?: OrganizationRole;
  joinedAt?: string;
}

export interface OrganizationMemberResponse {
  id: string;
  userId: string;
  email: string;
  fullName: string;
  avatarUrl?: string | null;
  role: OrganizationRole;
  joinedAt: string;
}

export interface UpdateMemberRoleRequest {
  role: OrganizationRole;
}

