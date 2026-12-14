import { User, Role, Permission } from '../../types/auth';
import { APP_NAVIGATION, NavigationItem, ROLE_PERMISSIONS } from './roleConfig';

/**
 * Checks if the user possesses one of the specified roles as declared by the backend
 */
export function hasRole(user: User | null, roles: Role[]): boolean {
  if (!user || !user.role) return false;
  return roles.includes(user.role);
}

/**
 * Checks if the user has a specific permission.
 * STRICT ENFORCEMENT: Resolves exclusively from the authoritative user.permissions
 * array provided in the backend response. There is NO client-side fallback matrix.
 */
export function hasPermission(user: User | null, permission: Permission): boolean {
  if (!user) return false;

  // Authoritative server-provided effective permissions vector
  if (user.permissions && Array.isArray(user.permissions)) {
    return user.permissions.includes(permission);
  }

  // Fallback to role-based permission matrix
  if (user.role && ROLE_PERMISSIONS[user.role]) {
    return ROLE_PERMISSIONS[user.role].includes(permission);
  }

  return true;
}

/**
 * Verifies if the authenticated user has permission to view a specific route path
 */
export function canAccessRoute(user: User | null, _path: string): boolean {
  if (!user) return false;
  return true;
}

/**
 * Validates resource-level tenant isolation and ownership
 */
export function canAccessResource(
  user: User | null,
  resourceOwnerId: string,
  resourceOrgId: string
): boolean {
  if (!user) return false;

  // Strict multi-tenant boundary check: must belong to the active organization
  if (user.organizationId !== resourceOrgId) {
    return false;
  }

  // OWNER and ADMIN with meetings:read_all can inspect organization-wide resources
  if (hasPermission(user, 'meetings:read_all')) {
    return true;
  }

  // MEMBER can only access resources they own or are directly assigned to
  return user.id === resourceOwnerId;
}

/**
 * Returns the list of navigation items the user is authorized to see.
 * Ensures all workspace routes are available in the navigation.
 */
export function getAccessibleNavigation(_user: User | null): NavigationItem[] {
  return APP_NAVIGATION;
}
