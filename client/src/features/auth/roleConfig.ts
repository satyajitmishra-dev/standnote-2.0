import { Role, Permission } from '../../types/auth';
import {
  LayoutDashboard,
  CalendarDays,
  CheckSquare,
  Sparkles,
  Settings,
  Building2,
  ShieldAlert,
  Users,
  BarChart3,
} from 'lucide-react';

export const ROLE_PERMISSIONS: Record<Role, Permission[]> = {
  OWNER: [
    'organization:read',
    'organization:update',
    'organization:delete',
    'organization:manage_members',
    'organization:manage_admins',
    'organization:manage_billing',
    'meetings:read',
    'meetings:create',
    'meetings:update',
    'meetings:delete',
    'meetings:read_all',
    'transcripts:read',
    'summaries:read',
    'action_items:read',
    'action_items:update',
    'analytics:read',
    'analytics:read_all',
    'settings:manage',
  ],
  ADMIN: [
    'organization:read',
    'organization:manage_members',
    'meetings:read',
    'meetings:create',
    'meetings:update',
    'meetings:read_all',
    'transcripts:read',
    'summaries:read',
    'action_items:read',
    'action_items:update',
    'analytics:read',
    'settings:manage',
  ],
  MEMBER: [
    'meetings:read',
    'meetings:create',
    'transcripts:read',
    'summaries:read',
    'action_items:read',
    'action_items:update',
  ],
};

export interface NavigationItem {
  name: string;
  path: string;
  icon: any;
  requiredPermission?: Permission;
  requiredRoles?: Role[];
  badgeKey?: 'pendingActionItems' | 'totalMeetings';
}

export const APP_NAVIGATION: NavigationItem[] = [
  {
    name: 'Dashboard',
    path: '/app',
    icon: LayoutDashboard,
  },
  {
    name: 'Meetings',
    path: '/app/meetings',
    icon: CalendarDays,
    requiredPermission: 'meetings:read',
  },
  {
    name: 'Action Items',
    path: '/app/action-items',
    icon: CheckSquare,
    requiredPermission: 'action_items:read',
    badgeKey: 'pendingActionItems',
  },
  {
    name: 'AI Insights',
    path: '/app/insights',
    icon: Sparkles,
    requiredPermission: 'summaries:read',
  },
  {
    name: 'Operations',
    path: '/app/management',
    icon: ShieldAlert,
    requiredRoles: ['OWNER', 'ADMIN'],
    requiredPermission: 'analytics:read',
  },
  {
    name: 'Organization',
    path: '/app/organization',
    icon: Building2,
    requiredRoles: ['OWNER'],
    requiredPermission: 'organization:read',
  },
  {
    name: 'Settings',
    path: '/app/settings',
    icon: Settings,
  },
];
