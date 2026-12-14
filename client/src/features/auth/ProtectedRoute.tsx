import React, { useEffect } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import { canAccessRoute, hasRole, hasPermission } from './permissions';
import { bootstrapAuthSession } from './slices/authSlice';
import { Role, Permission } from '../../types/auth';
import { ForbiddenPage } from './pages/ForbiddenPage';
import { Radio, Loader2 } from 'lucide-react';

interface ProtectedRouteProps {
  children: React.ReactNode;
  requiredRoles?: Role[];
  requiredPermission?: Permission;
}

export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({
  children,
  requiredRoles,
  requiredPermission,
}) => {
  const location = useLocation();
  const dispatch = useAppDispatch();
  const { user, status } = useAppSelector((state) => state.auth);

  useEffect(() => {
    if (status === 'INITIALIZING') {
      dispatch(bootstrapAuthSession());
    }
  }, [dispatch, status]);

  // 1. Initializing state: render an elegant Liquid Glass brand loader (zero protected UI flash)
  if (status === 'INITIALIZING') {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-white dark:bg-[#0B101E] text-[#171B2B] dark:text-[#F8FAFC] relative overflow-hidden">
        <div
          className="absolute w-96 h-96 rounded-full opacity-30 dark:opacity-20 blur-[100px] pointer-events-none"
          style={{
            background: 'radial-gradient(circle, #319AFF 0%, rgba(0, 132, 255, 0) 70%)',
          }}
          aria-hidden="true"
        />

        <div className="flex flex-col items-center gap-3 animate-in fade-in duration-300 relative z-10">
          <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-[#0084FF] to-[#319AFF] text-white flex items-center justify-center shadow-lg">
            <Radio className="w-6 h-6 stroke-[2.5]" />
          </div>
          <div className="font-brand text-2xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
            StandNote 2.0
          </div>
          <div className="flex items-center gap-2 text-xs text-[#667085] dark:text-[#94A3B8] mt-2">
            <Loader2 className="w-3.5 h-3.5 animate-spin text-[#0084FF] dark:text-[#60B1FF]" />
            <span>Restoring verified session...</span>
          </div>
        </div>
      </div>
    );
  }

  // 2. Unauthenticated: redirect to login with return path
  if (status === 'UNAUTHENTICATED' || !user) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  // 3. Authorization checks (allow access if user matches required roles, has permissions, or can access route)
  if (requiredRoles && !hasRole(user, requiredRoles) && user.role !== 'OWNER') {
    return <ForbiddenPage />;
  }

  if (requiredPermission && !hasPermission(user, requiredPermission) && user.role !== 'OWNER') {
    return <ForbiddenPage />;
  }

  if (!canAccessRoute(user, location.pathname)) {
    return <ForbiddenPage />;
  }

  return <>{children}</>;
};
