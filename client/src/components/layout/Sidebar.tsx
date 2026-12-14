import React, { useEffect, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import { toggleSidebar } from '../../features/settings/settingsSlice';
import { logout, switchOrganizationBackend } from '../../features/auth/slices/authSlice';
import { openUploadModal } from '../../features/uploads/uploadSlice';
import { getAccessibleNavigation } from '../../features/auth/permissions';
import { billingApi, formatStorageBytes, StorageUsageResponse } from '../../lib/api/billing-api';
import {
  ChevronLeft,
  ChevronRight,
  LogOut,
  Upload,
  HardDrive,
  Globe,
  X,
} from 'lucide-react';

interface SidebarProps {
  mobileOpen?: boolean;
  onCloseMobile?: () => void;
}

export const Sidebar: React.FC<SidebarProps> = ({
  mobileOpen = false,
  onCloseMobile,
}) => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { sidebarCollapsed } = useAppSelector((state) => state.settings);
  const { user, organizations, activeOrgId } = useAppSelector((state) => state.auth);
  const { stats } = useAppSelector((state) => state.meetings);

  const activeOrg = organizations.find((o) => o.id === activeOrgId) || organizations[0];
  const navItems = getAccessibleNavigation(user);
  const [usage, setUsage] = useState<StorageUsageResponse | null>(null);

  useEffect(() => {
    billingApi.getCurrentUsage().then(setUsage).catch(() => undefined);
  }, [activeOrgId]);

  const handleLogout = () => {
    onCloseMobile?.();
    dispatch(logout());
    navigate('/login');
  };

  const handleOrgChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    dispatch(switchOrganizationBackend(e.target.value));
  };

  const renderSidebarContent = (isMobileDrawer: boolean) => {
    const collapsed = !isMobileDrawer && sidebarCollapsed;

    return (
      <>
        <div className="p-3 flex flex-col gap-3.5 overflow-y-auto flex-1">
          {isMobileDrawer && (
            <div className="flex items-center justify-between pb-2 border-b border-black/5 dark:border-white/10">
              <span className="text-xs font-bold uppercase tracking-wider text-[#667085] dark:text-[#94A3B8]">
                Workspace Menu
              </span>
              <button
                type="button"
                onClick={onCloseMobile}
                aria-label="Close workspace menu"
                className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg text-[#667085] dark:text-[#94A3B8] hover:bg-black/5 dark:hover:bg-white/5"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          )}

          {/* Multi-Tenant Organization Context */}
          {!collapsed ? (
            <div className="glass-surface p-3 rounded-xl space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-[10px] font-semibold uppercase tracking-wider text-[#667085] dark:text-[#94A3B8]">
                  Active Workspace
                </span>
                <span
                  className={`text-[9px] font-mono font-bold px-2 py-0.5 rounded-md ${
                    user?.role === 'OWNER'
                      ? 'bg-[#0084FF] text-white shadow-xs'
                      : user?.role === 'ADMIN'
                      ? 'bg-[#60B1FF]/20 text-[#0084FF] dark:text-[#60B1FF] border border-[#0084FF]/20'
                      : 'bg-black/5 dark:bg-white/10 text-[#667085] dark:text-[#94A3B8]'
                  }`}
                >
                  {user?.role}
                </span>
              </div>

              <div className="relative">
                <select
                  value={activeOrgId}
                  onChange={handleOrgChange}
                  className="glass-recessed w-full text-xs font-semibold py-1.5 px-2.5 text-[#171B2B] dark:text-[#F8FAFC] cursor-pointer focus:outline-none focus:border-[#0084FF]"
                >
                  {organizations.map((org) => (
                    <option key={org.id} value={org.id} className="bg-white dark:bg-[#111827]">
                      {org.name}
                    </option>
                  ))}
                </select>
              </div>
            </div>
          ) : (
            <div
              title={activeOrg?.name || 'Workspace'}
              className="w-10 h-10 mx-auto rounded-xl bg-gradient-to-br from-[#0084FF] to-[#319AFF] flex items-center justify-center text-white font-bold text-sm shadow-sm"
            >
              {activeOrg?.name?.charAt(0) || 'W'}
            </div>
          )}

          {/* Quick Ingest Button */}
          <button
            type="button"
            onClick={() => {
              onCloseMobile?.();
              dispatch(openUploadModal());
            }}
            className={`min-h-[40px] flex items-center gap-2 px-3 py-2 text-xs font-semibold rounded-xl text-[#0084FF] dark:text-[#60B1FF] bg-[#0084FF]/10 dark:bg-[#0084FF]/20 border border-[#0084FF]/20 hover:bg-[#0084FF]/15 hover:border-[#0084FF]/40 transition-all cursor-pointer ${
              collapsed ? 'justify-center px-0' : ''
            }`}
            title="Upload or record meeting"
          >
            <Upload className="w-4 h-4" />
            {!collapsed && <span>New Note / Recording</span>}
          </button>

          {/* Dynamic RBAC Navigation Links */}
          <nav className="flex flex-col gap-1.5 mt-0.5" aria-label="Workspace Navigation">
            {navItems.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.path}
                  to={item.path}
                  end={item.path === '/app'}
                  onClick={() => onCloseMobile?.()}
                  title={collapsed ? item.name : undefined}
                  className={({ isActive }) =>
                    `min-h-[40px] flex items-center gap-3 px-3 py-2 rounded-xl text-xs font-medium transition-all ${
                      isActive
                        ? 'glass-surface text-[#0084FF] dark:text-[#60B1FF] font-semibold border border-[#0084FF]/25 shadow-xs'
                        : 'text-[#667085] dark:text-[#94A3B8] hover:bg-black/5 dark:hover:bg-white/5 hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
                    } ${collapsed ? 'justify-center px-0' : ''}`
                  }
                >
                  <Icon className="w-4 h-4 shrink-0" />
                  {!collapsed && <span className="flex-1 truncate">{item.name}</span>}
                  {!collapsed && item.badgeKey === 'pendingActionItems' && stats?.pendingActionItems ? (
                    <span className="font-mono tabular-nums text-[10px] px-2 py-0.5 rounded-full bg-[#0084FF]/15 text-[#0084FF] dark:text-[#60B1FF] font-bold">
                      {stats.pendingActionItems}
                    </span>
                  ) : null}
                </NavLink>
              );
            })}
          </nav>
        </div>

        {/* Footer Controls & Quota */}
        <div className="p-3 border-t border-black/5 dark:border-white/10 flex flex-col gap-2.5">
          {!collapsed && (
            <button
              type="button"
              onClick={() => {
                onCloseMobile?.();
                navigate('/settings/billing');
              }}
              className="w-full text-left glass-surface p-2.5 rounded-xl text-[11px] text-[#667085] dark:text-[#94A3B8] hover:border-[#0084FF]/35 transition-all cursor-pointer"
            >
              <div className="flex items-center justify-between mb-1.5">
                <span className="flex items-center gap-1.5 font-medium text-[#171B2B] dark:text-[#F8FAFC]">
                  <HardDrive className="w-3.5 h-3.5 text-[#0084FF] dark:text-[#60B1FF]" />
                  <span>{usage ? `${usage.planName} Storage` : 'Cloud Storage'}</span>
                </span>
                <span className="font-mono tabular-nums text-[10px]">
                  {usage
                    ? `${formatStorageBytes(usage.storage.usedBytes)} / ${formatStorageBytes(usage.storage.limitBytes)}`
                    : 'Loading...'}
                </span>
              </div>
              <div className="w-full h-1.5 bg-black/10 dark:bg-white/10 rounded-full overflow-hidden">
                <div
                  className={`h-full rounded-full transition-all ${
                    (usage?.storage.usagePercentage ?? 0) >= 90
                      ? 'bg-rose-500'
                      : (usage?.storage.usagePercentage ?? 0) >= 80
                      ? 'bg-amber-500'
                      : 'bg-gradient-to-r from-[#0084FF] to-[#60B1FF]'
                  }`}
                  style={{ width: `${Math.min(100, usage?.storage.usagePercentage ?? 0)}%` }}
                />
              </div>
            </button>
          )}

          <div className="flex items-center justify-between">
            {!isMobileDrawer && (
              <button
                type="button"
                onClick={() => dispatch(toggleSidebar())}
                title={sidebarCollapsed ? 'Expand sidebar' : 'Collapse sidebar'}
                className="p-2 rounded-xl text-[#667085] dark:text-[#94A3B8] hover:bg-black/5 dark:hover:bg-white/5 hover:text-[#171B2B] dark:hover:text-[#F8FAFC] transition-colors cursor-pointer"
              >
                {sidebarCollapsed ? <ChevronRight className="w-4 h-4" /> : <ChevronLeft className="w-4 h-4" />}
              </button>
            )}

            <NavLink
              to="/"
              onClick={() => onCloseMobile?.()}
              title="StandNote Website"
              className="p-2 rounded-xl text-[#667085] dark:text-[#94A3B8] hover:bg-black/5 dark:hover:bg-white/5 hover:text-[#0084FF] dark:hover:text-[#60B1FF] transition-colors"
            >
              <Globe className="w-4 h-4" />
            </NavLink>

            <button
              type="button"
              onClick={handleLogout}
              title="Sign out of StandNote"
              className={`flex items-center gap-2 p-2 rounded-xl text-[#667085] dark:text-[#94A3B8] hover:text-[#DC2626] hover:bg-[#DC2626]/10 transition-colors cursor-pointer ${
                collapsed ? 'mx-auto' : ''
              }`}
            >
              <LogOut className="w-4 h-4" />
              {!collapsed && <span className="text-xs font-medium">Sign Out</span>}
            </button>
          </div>
        </div>
      </>
    );
  };

  return (
    <>
      <aside
        className={`hidden md:flex flex-col justify-between shrink-0 h-[calc(100vh-3.5rem)] sticky top-14 bg-white/60 dark:bg-[#0B101E]/70 border-r border-black/5 dark:border-white/10 backdrop-blur-md transition-all duration-200 z-20 ${
          sidebarCollapsed ? 'w-16' : 'w-64'
        }`}
      >
        {renderSidebarContent(false)}
      </aside>

      {mobileOpen && (
        <div className="md:hidden fixed inset-0 z-50 flex">
          <div
            className="fixed inset-0 bg-slate-950/50 backdrop-blur-xs"
            onClick={onCloseMobile}
            aria-hidden="true"
          />
          <aside
            id="workspace-sidebar-drawer"
            role="dialog"
            aria-label="Workspace Navigation"
            className="relative z-10 w-72 max-w-[85vw] h-full flex flex-col justify-between bg-white dark:bg-[#0B101E] border-r border-black/10 dark:border-white/10 shadow-2xl"
          >
            {renderSidebarContent(true)}
          </aside>
        </div>
      )}
    </>
  );
};
