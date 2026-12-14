import React, { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import { setThemeMode, ThemeMode } from '../../features/settings/settingsSlice';
import { openUploadModal } from '../../features/uploads/uploadSlice';
import { logout } from '../../features/auth/slices/authSlice';
import { APP_NAVIGATION } from '../../features/auth/roleConfig';
import { NotificationBell } from './NotificationBell';
import {
  Sun,
  Moon,
  Laptop,
  Plus,
  Radio,
  ChevronDown,
  LogOut,
  Settings,
  ShieldCheck,
  Building2,
  Puzzle,
} from 'lucide-react';

export const TopNav: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { themeMode } = useAppSelector((state) => state.settings);
  const { user } = useAppSelector((state) => state.auth);
  const [profileDropdownOpen, setProfileDropdownOpen] = useState(false);

  const cycleTheme = () => {
    const modes: ThemeMode[] = ['system', 'light', 'dark'];
    const currentIndex = modes.indexOf(themeMode);
    const nextMode = modes[(currentIndex + 1) % modes.length];
    dispatch(setThemeMode(nextMode));
  };

  const handleLogout = () => {
    dispatch(logout());
    setProfileDropdownOpen(false);
    navigate('/login');
  };

  return (
    <header className="sticky top-0 z-30 w-full h-14 bg-white/70 dark:bg-[#0B101E]/80 border-b border-black/5 dark:border-white/10 backdrop-blur-md transition-colors">
      <div className="h-full max-w-7xl mx-auto px-3 sm:px-6 lg:px-8 flex items-center justify-between gap-2 sm:gap-6">
        {/* Zone 1: Brand Wordmark */}
        <div className="flex items-center gap-3 sm:gap-4 min-w-0">
          <NavLink
            to="/app"
            className="flex items-center gap-2 text-lg font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC] whitespace-nowrap shrink-0 group"
          >
            <div className="w-8 h-8 rounded-xl bg-gradient-to-br from-[#0084FF] to-[#319AFF] flex items-center justify-center text-white shadow-md group-hover:scale-105 transition-transform">
              <Radio className="w-4 h-4 stroke-[2.5]" />
            </div>
            <span className="font-brand text-lg sm:text-xl tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">StandNote</span>
            <span className="hidden sm:inline-block text-[10px] font-mono font-bold text-[#0084FF] dark:text-[#60B1FF] px-1.5 py-0.5 rounded-full bg-[#0084FF]/10 dark:bg-white/10 border border-[#0084FF]/20">
              2.0
            </span>
          </NavLink>

          <NavLink
            to="/"
            className="hidden sm:inline-block text-[11px] font-medium text-[#667085] dark:text-[#94A3B8] hover:text-[#0084FF] dark:hover:text-[#60B1FF] transition-colors"
          >
            ← Public Website
          </NavLink>
        </div>

        {/* Zone 2: Navigation Links - Show all workspace routes */}
        <nav className="hidden lg:flex items-center gap-4 xl:gap-5 text-xs xl:text-sm font-medium">
          {APP_NAVIGATION.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              end={item.path === '/app'}
              className={({ isActive }) =>
                `whitespace-nowrap shrink-0 transition-colors ${
                  isActive
                    ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold'
                    : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
                }`
              }
            >
              {item.name}
            </NavLink>
          ))}
        </nav>

        {/* Zone 3: Actions + Theme + Profile Menu (Server-Authoritative RBAC, No Role Switching) */}
        <div className="flex items-center gap-1.5 sm:gap-3 shrink-0 relative">
          {/* Notification Bell */}
          <NotificationBell />

          {/* 3-Mode Theme Toggle */}
          <button
            type="button"
            onClick={cycleTheme}
            title={`Current theme: ${themeMode.toUpperCase()} (Click to cycle Light / Dark / System)`}
            aria-label={`Cycle theme mode (current: ${themeMode})`}
            className="min-h-[40px] min-w-[40px] p-2 rounded-xl text-[#667085] dark:text-[#94A3B8] glass-surface hover:text-[#171B2B] dark:hover:text-[#F8FAFC] transition-colors flex items-center justify-center"
          >
            {themeMode === 'system' ? (
              <Laptop className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
            ) : themeMode === 'dark' ? (
              <Moon className="w-4 h-4 text-[#60B1FF]" />
            ) : (
              <Sun className="w-4 h-4 text-[#0084FF]" />
            )}
          </button>

          <button
            onClick={() => window.dispatchEvent(new CustomEvent('standnote_open_ext_guide'))}
            title="Install Chrome Extension"
            aria-label="Install Chrome Extension"
            className="hidden sm:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-medium text-[#171B2B] dark:text-[#F8FAFC] glass-surface hover:border-[#0084FF]/35 transition-colors cursor-pointer"
          >
            <Puzzle className="w-3.5 h-3.5 text-[#0084FF] dark:text-[#60B1FF]" />
            <span>Extension</span>
          </button>

          <button
            type="button"
            onClick={() => dispatch(openUploadModal())}
            aria-label="Upload Meeting"
            className="glass-btn-primary min-h-[40px] flex items-center justify-center gap-1.5 px-2.5 sm:px-3.5 py-1.5 text-xs whitespace-nowrap shrink-0 shadow-md"
          >
            <Plus className="w-4 h-4" />
            <span className="hidden sm:inline">Upload Meeting</span>
          </button>

          {/* Profile & Role Badge Menu (Read-only Server Role Display) */}
          <div className="relative">
            <button
              onClick={() => setProfileDropdownOpen(!profileDropdownOpen)}
              className="flex items-center gap-2 p-1.5 rounded-xl glass-surface hover:border-[#0084FF]/25 transition-all"
            >
              <div
                title={user?.email || 'User'}
                className="w-7 h-7 rounded-lg bg-gradient-to-br from-[#0084FF] to-[#319AFF] text-white flex items-center justify-center font-bold text-xs shadow-xs"
              >
                {user?.fullName?.charAt(0) || 'U'}
              </div>
              <span className="hidden sm:inline text-xs font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                {user?.fullName?.split(' ')[0]}
              </span>
              <span
                className={`hidden sm:inline text-[9px] font-mono font-bold px-2 py-0.5 rounded-md ${
                  user?.role === 'OWNER'
                    ? 'bg-[#0084FF] text-white shadow-xs'
                    : user?.role === 'ADMIN'
                    ? 'bg-[#60B1FF]/25 text-[#0084FF] dark:text-[#60B1FF] border border-[#0084FF]/20'
                    : 'bg-black/5 dark:bg-white/10 text-[#667085] dark:text-[#94A3B8]'
                }`}
              >
                {user?.role}
              </span>
              <ChevronDown className="w-3.5 h-3.5 text-[#667085] dark:text-[#94A3B8]" />
            </button>

            {/* Profile Dropdown */}
            {profileDropdownOpen && (
              <div className="absolute right-0 mt-2 w-64 glass-elevated p-4 z-50 space-y-3 rounded-2xl shadow-2xl border border-black/5 dark:border-white/10 animate-in fade-in duration-100">
                <div className="space-y-1 border-b border-black/5 dark:border-white/10 pb-3">
                  <div className="text-xs font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                    {user?.fullName}
                  </div>
                  <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] truncate">
                    {user?.email}
                  </div>
                  <div className="flex items-center gap-1.5 pt-1">
                    <span className="text-[9px] font-mono font-bold px-2 py-0.5 rounded-md bg-[#0084FF]/15 text-[#0084FF] dark:text-[#60B1FF]">
                      {user?.role}
                    </span>
                    <span className="text-[11px] text-[#667085] dark:text-[#94A3B8] truncate">
                      {user?.organization}
                    </span>
                  </div>
                </div>

                <div className="space-y-1">
                  <NavLink
                    to="/app/settings"
                    onClick={() => setProfileDropdownOpen(false)}
                    className="flex items-center gap-2 px-2.5 py-2 text-xs font-medium text-[#667085] dark:text-[#94A3B8] hover:text-[#0084FF] dark:hover:text-[#60B1FF] hover:bg-black/5 dark:hover:bg-white/5 rounded-xl transition-colors"
                  >
                    <Settings className="w-3.5 h-3.5" />
                    <span>Workspace Settings</span>
                  </NavLink>

                  <button
                    onClick={handleLogout}
                    className="w-full flex items-center gap-2 px-2.5 py-2 text-xs font-medium text-[#DC2626] hover:bg-[#DC2626]/10 rounded-xl transition-colors text-left"
                  >
                    <LogOut className="w-3.5 h-3.5" />
                    <span>Sign Out</span>
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </header>
  );
};
