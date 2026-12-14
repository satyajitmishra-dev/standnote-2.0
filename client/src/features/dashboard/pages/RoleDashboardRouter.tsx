import React from 'react';
import { useAppSelector } from '../../../app/hooks';
import { OwnerDashboard } from './OwnerDashboard';
import { AdminDashboard } from './AdminDashboard';
import { MemberDashboard } from './MemberDashboard';

export const RoleDashboardRouter: React.FC = () => {
  const { user } = useAppSelector((state) => state.auth);

  if (user?.role === 'OWNER') {
    return <OwnerDashboard />;
  }

  if (user?.role === 'ADMIN') {
    return <AdminDashboard />;
  }

  return <MemberDashboard />;
};
