import React from 'react';
import { useAppSelector } from '../../app/hooks';
import { hasRole, hasPermission } from './permissions';
import { Role, Permission } from '../../types/auth';

interface PermissionGateProps {
  children: React.ReactNode;
  roles?: Role[];
  permission?: Permission;
  fallback?: React.ReactNode;
}

export const PermissionGate: React.FC<PermissionGateProps> = ({
  children,
  roles,
  permission,
  fallback = null,
}) => {
  const { user } = useAppSelector((state) => state.auth);

  if (roles && !hasRole(user, roles)) {
    return <>{fallback}</>;
  }

  if (permission && !hasPermission(user, permission)) {
    return <>{fallback}</>;
  }

  return <>{children}</>;
};
