import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { setThemeMode } from '../settingsSlice';
import {
  Sun,
  Moon,
  Laptop,
  Sparkles,
  ShieldCheck,
  CreditCard,
  Building2,
  Puzzle,
  ArrowRight,
  UserCheck,
} from 'lucide-react';

export const SettingsPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { themeMode, effectiveTheme } = useAppSelector((state) => state.settings);
  const { user } = useAppSelector((state) => state.auth);

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header */}
      <div className="pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-[11px] font-semibold text-[#0084FF] bg-[#0084FF]/10 dark:bg-[#0084FF]/20 border border-[#0084FF]/20 mb-2">
          <Sparkles className="w-3 h-3" />
          <span>Preferences &amp; Account</span>
        </div>
        <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
          Workspace Settings
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 mt-1">
          Manage your appearance preferences, active workspace profile, billing, and Chrome extension setup.
        </p>
      </div>

      {/* Section 1: Interface Theme */}
      <div className="p-6 rounded-2xl glass-surface space-y-4">
        <div>
          <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
            <Sparkles className="w-4 h-4 text-[#0084FF]" />
            <span>Interface Appearance</span>
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Choose your preferred color theme or synchronize with operating system defaults.
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-1">
          <button
            type="button"
            onClick={() => dispatch(setThemeMode('system'))}
            className={`min-h-[88px] p-4 rounded-xl text-left transition-all cursor-pointer ${
              themeMode === 'system'
                ? 'glass-elevated border-2 border-[#0084FF] shadow-xs'
                : 'glass-surface hover:border-[#0084FF]/30'
            }`}
          >
            <div className="flex items-center justify-between mb-1.5">
              <span className="flex items-center gap-2 text-xs font-semibold text-slate-900 dark:text-white">
                <Laptop className="w-4 h-4 text-[#0084FF]" />
                <span>System Dynamic</span>
              </span>
              {themeMode === 'system' && (
                <span className="w-2.5 h-2.5 rounded-full bg-[#0084FF] shadow-xs" />
              )}
            </div>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              Syncs with OS preference (currently: {effectiveTheme === 'dark' ? 'Liquid Dark' : 'Ice White Light'})
            </p>
          </button>

          <button
            type="button"
            onClick={() => dispatch(setThemeMode('light'))}
            className={`min-h-[88px] p-4 rounded-xl text-left transition-all cursor-pointer ${
              themeMode === 'light'
                ? 'glass-elevated border-2 border-[#0084FF] shadow-xs'
                : 'glass-surface hover:border-[#0084FF]/30'
            }`}
          >
            <div className="flex items-center justify-between mb-1.5">
              <span className="flex items-center gap-2 text-xs font-semibold text-slate-900 dark:text-white">
                <Sun className="w-4 h-4 text-[#0084FF]" />
                <span>Ice White Light</span>
              </span>
              {themeMode === 'light' && (
                <span className="w-2.5 h-2.5 rounded-full bg-[#0084FF] shadow-xs" />
              )}
            </div>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              Clean translucent light surfaces with electric blue accents.
            </p>
          </button>

          <button
            type="button"
            onClick={() => dispatch(setThemeMode('dark'))}
            className={`min-h-[88px] p-4 rounded-xl text-left transition-all cursor-pointer ${
              themeMode === 'dark'
                ? 'glass-elevated border-2 border-[#0084FF] shadow-xs'
                : 'glass-surface hover:border-[#0084FF]/30'
            }`}
          >
            <div className="flex items-center justify-between mb-1.5">
              <span className="flex items-center gap-2 text-xs font-semibold text-slate-900 dark:text-white">
                <Moon className="w-4 h-4 text-[#60B1FF]" />
                <span>Liquid Glass Dark</span>
              </span>
              {themeMode === 'dark' && (
                <span className="w-2.5 h-2.5 rounded-full bg-[#60B1FF] shadow-xs" />
              )}
            </div>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              Deep navy glass surfaces with crisp contrast for focused work.
            </p>
          </button>
        </div>
      </div>

      {/* Section 2: Account & Workspace Profile */}
      <div className="p-6 rounded-2xl glass-surface space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
              <UserCheck className="w-4 h-4 text-[#0084FF]" />
              <span>Account &amp; Workspace Role</span>
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Your workspace membership and permissions are managed by your organization owner.
            </p>
          </div>
          <span className="self-start sm:self-auto px-3 py-1 rounded-lg text-xs font-mono font-semibold text-[#0084FF] dark:text-[#60B1FF] bg-[#0084FF]/10 border border-[#0084FF]/20">
            Role: {user?.role || 'MEMBER'}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
          <div className="glass-recessed p-3.5 rounded-xl space-y-1">
            <span className="text-[11px] text-slate-500 dark:text-slate-400">Signed in as</span>
            <p className="font-semibold text-slate-900 dark:text-white truncate">{user?.fullName || '—'}</p>
          </div>
          <div className="glass-recessed p-3.5 rounded-xl space-y-1">
            <span className="text-[11px] text-slate-500 dark:text-slate-400">Email Address</span>
            <p className="font-semibold text-slate-900 dark:text-white truncate">{user?.email || '—'}</p>
          </div>
          <div className="glass-recessed p-3.5 rounded-xl space-y-1">
            <span className="text-[11px] text-slate-500 dark:text-slate-400">Active Workspace</span>
            <p className="font-semibold text-slate-900 dark:text-white truncate">{user?.organization || '—'}</p>
          </div>
        </div>

        <div className="flex items-center gap-2 text-xs text-emerald-600 dark:text-emerald-400 font-medium pt-1">
          <ShieldCheck className="w-4 h-4 shrink-0" />
          <span>Email verified · Organization-isolated workspace active</span>
        </div>
      </div>

      {/* Section 3: Quick Management Shortcuts */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <button
          type="button"
          onClick={() => navigate('/settings/billing')}
          className="glass-card-interactive p-5 text-left space-y-2 cursor-pointer"
        >
          <div className="flex items-center justify-between text-[#0084FF] dark:text-[#60B1FF]">
            <CreditCard className="w-5 h-5" />
            <ArrowRight className="w-4 h-4" />
          </div>
          <h3 className="text-xs font-semibold text-slate-900 dark:text-white">
            Billing &amp; Storage Usage
          </h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            View storage quotas, manage your plan, or configure Razorpay AutoPay.
          </p>
        </button>

        <button
          type="button"
          onClick={() => navigate('/app/organization')}
          className="glass-card-interactive p-5 text-left space-y-2 cursor-pointer"
        >
          <div className="flex items-center justify-between text-[#0084FF] dark:text-[#60B1FF]">
            <Building2 className="w-5 h-5" />
            <ArrowRight className="w-4 h-4" />
          </div>
          <h3 className="text-xs font-semibold text-slate-900 dark:text-white">
            Team &amp; Invitations
          </h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            Invite teammates, update roles, and manage workspace settings.
          </p>
        </button>

        <button
          type="button"
          onClick={() => window.dispatchEvent(new CustomEvent('standnote_open_ext_guide'))}
          className="glass-card-interactive p-5 text-left space-y-2 cursor-pointer"
        >
          <div className="flex items-center justify-between text-[#0084FF] dark:text-[#60B1FF]">
            <Puzzle className="w-5 h-5" />
            <ArrowRight className="w-4 h-4" />
          </div>
          <h3 className="text-xs font-semibold text-slate-900 dark:text-white">
            Chrome Extension
          </h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            Install or connect the StandNote Chrome extension for Google Meet capture.
          </p>
        </button>
      </div>
    </div>
  );
};
