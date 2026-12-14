export interface UserResponse {
  id: string;
  fullName: string;
  email: string;
  status: string;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserResponse;
}

export type OrganizationRole = 'OWNER' | 'ADMIN' | 'MEMBER' | 'VIEWER';

export interface UserOrganizationDto {
  organizationId: string;
  name: string;
  slug: string;
  role?: OrganizationRole;
  joinedAt?: string;
}

export interface OrganizationItem {
  id: string;
  name: string;
  slug: string;
  role: OrganizationRole;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  empty: boolean;
}

export interface AuthSession {
  accessToken: string;
  refreshToken: string;
  expiresAt: number;
  user: UserResponse;
}
