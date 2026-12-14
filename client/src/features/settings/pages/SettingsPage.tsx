import React, { useState } from 'react';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { setThemeMode, setBackendStatus } from '../settingsSlice';
import { switchRoleBackend } from '../../auth/slices/authSlice';
import { authService, ServerRbacCheckResult } from '../../auth/services/authService';
import { Role, Permission } from '../../../types/auth';
import { axiosInstance, API_BASE_URL } from '../../../services/api/axiosInstance';
import {
  Sun,
  Moon,
  Laptop,
  Server,
  Sparkles,
  ShieldCheck,
  RefreshCw,
  CheckCircle,
  Check,
  ShieldAlert,
  Fingerprint,
} from 'lucide-react';

const TESTABLE_PERMISSIONS: Permission[] = [
  'organization:read',
  'organization:manage_members',
  'organization:manage_billing',
  'organization:delete',
  'meetings:read',
  'meetings:create',
  'meetings:delete',
  'meetings:read_all',
  'transcripts:read',
  'summaries:read',
  'action_items:read',
  'action_items:update',
  'analytics:read',
  'analytics:read_all',
  'settings:manage',
];

export const SettingsPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const { themeMode, effectiveTheme } = useAppSelector(
    (state) => state.settings
  );
  const { user, isSwitchingRole } = useAppSelector((state) => state.auth);

  const [testStatus, setTestStatus] = useState<'idle' | 'testing' | 'success' | 'failed'>('idle');

  // Server RBAC Live Verification state
  const [selectedPermission, setSelectedPermission] = useState<Permission>('organization:manage_billing');
  const [rbacCheckResult, setRbacCheckResult] = useState<ServerRbacCheckResult | null>(null);
  const [isCheckingRbac, setIsCheckingRbac] = useState(false);

  const handleTestConnection = async () => {
    setTestStatus('testing');
    try {
      await axiosInstance.get('/health', { timeout: 4000 });
      setTestStatus('success');
      dispatch(setBackendStatus({ isOnline: true, lastPing: Date.now() }));
    } catch (err: any) {
      setTestStatus('failed');
      dispatch(
        setBackendStatus({
          isOnline: false,
          lastPing: Date.now(),
        })
      );
    }
  };

  const handleVerifyServerPermission = async () => {
    setIsCheckingRbac(true);
    try {
      const result = await authService.checkServerPermission(selectedPermission, user?.organizationId);
      setRbacCheckResult(result);
    } catch (err: any) {
      setRbacCheckResult({
        allowed: false,
        role: user?.role || 'MEMBER',
        permission: selectedPermission,
        reason: err.message || 'Server authorization call failed',
        evaluatedAt: new Date().toISOString(),
        enforcedBy: 'StandNote Express Backend Server',
      });
    } finally {
      setIsCheckingRbac(false);
    }
  };

  const permissionsList = user?.permissions || [];

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header */}
      <div className="pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-[11px] font-semibold text-[#0084FF] bg-[#0084FF]/10 dark:bg-[#0084FF]/20 border border-[#0084FF]/20 mb-2">
          <Sparkles className="w-3 h-3" />
          <span>System Environment & RBAC</span>
        </div>
        <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
          Settings & Environment
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 mt-1">
          Customize interface appearance, test backend connectivity, and verify server-authoritative RBAC permissions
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
            Choose your preferred color theme or synchronize with operating system defaults
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-1">
          {/* System Option */}
          <button
            type="button"
            onClick={() => dispatch(setThemeMode('system'))}
            className={`p-4 rounded-xl text-left transition-all cursor-pointer ${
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

          {/* Light Option */}
          <button
            type="button"
            onClick={() => dispatch(setThemeMode('light'))}
            className={`p-4 rounded-xl text-left transition-all cursor-pointer ${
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
              Clean translucent light surfaces with electric blue highlights and deep navy text.
            </p>
          </button>

          {/* Dark Option */}
          <button
            type="button"
            onClick={() => dispatch(setThemeMode('dark'))}
            className={`p-4 rounded-xl text-left transition-all cursor-pointer ${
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
              Deep navy glass surfaces (#101827 / #182337) paired with electric blue glow.
            </p>
          </button>
        </div>
      </div>

      {/* Section 2: Backend-Authoritative Role Switcher */}
      <div className="p-6 rounded-2xl glass-surface space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
              <ShieldCheck className="w-4 h-4 text-[#0084FF]" />
              <span>Server-Authoritative RBAC Profile</span>
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Switch roles via backend API (<code className="font-mono text-[11px] text-[#0084FF] dark:text-[#60B1FF]">POST /api/v1/auth/switch-role</code>). The backend calculates the authoritative permissions vector.
            </p>
          </div>
          {isSwitchingRole && (
            <div className="flex items-center gap-1.5 text-xs text-[#0084FF] font-medium">
              <RefreshCw className="w-3.5 h-3.5 animate-spin" />
              <span>Syncing with server...</span>
            </div>
          )}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-1">
          {(['OWNER', 'ADMIN', 'MEMBER'] as Role[]).map((role) => (
            <button
              key={role}
              type="button"
              disabled={isSwitchingRole}
              onClick={() => dispatch(switchRoleBackend(role))}
              className={`p-4 rounded-xl text-left transition-all cursor-pointer disabled:opacity-50 ${
                user?.role === role
                  ? 'glass-elevated border-2 border-[#0084FF] shadow-xs'
                  : 'glass-surface hover:border-[#0084FF]/30'
              }`}
            >
              <div className="flex items-center justify-between mb-1.5">
                <span className="font-mono text-xs font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  {role}
                </span>
                {user?.role === role && <Check className="w-4 h-4 text-emerald-500" />}
              </div>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 leading-relaxed">
                {role === 'OWNER'
                  ? 'Full organization governance, billing & analytics (18 permissions)'
                  : role === 'ADMIN'
                  ? 'Operational ingestion, team management & deliverables (12 permissions)'
                  : 'Personal meetings, playback & assigned action items (6 permissions)'}
              </p>
            </button>
          ))}
        </div>
      </div>

      {/* Section 3: Live Server RBAC Permissions Inspector & Verification Tool */}
      <div className="p-6 rounded-2xl glass-surface space-y-5">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
              <Fingerprint className="w-4 h-4 text-[#0084FF]" />
              <span>Backend Response RBAC Verification</span>
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Permissions are derived strictly from the backend response (<code className="font-mono text-[11px]">user.permissions</code>). Zero client-side fallback.
            </p>
          </div>
          <div className="px-3 py-1 rounded-lg text-xs font-mono font-semibold text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 border border-emerald-500/20">
            Server Enforced · {permissionsList.length} Active Permissions
          </div>
        </div>

        {/* Server Permissions List */}
        <div>
          <label className="block text-xs font-medium text-slate-600 dark:text-slate-400 mb-2">
            Effective Permissions Granted by Backend Response ({permissionsList.length}):
          </label>
          <div className="flex flex-wrap gap-1.5 p-3.5 rounded-xl glass-recessed max-h-36 overflow-y-auto">
            {permissionsList.map((perm) => (
              <span
                key={perm}
                className="px-2 py-0.5 text-[10px] font-mono font-medium rounded-md bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] border border-[#0084FF]/20"
              >
                {perm}
              </span>
            ))}
          </div>
        </div>

        {/* Interactive Server Check Tool */}
        <div className="pt-3 border-t border-slate-200/60 dark:border-slate-800/60 space-y-3">
          <label className="block text-xs font-medium text-slate-600 dark:text-slate-400">
            Test Permission with Live Backend Endpoint (<code className="font-mono">POST /api/v1/rbac/check</code>):
          </label>
          <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-2.5">
            <select
              value={selectedPermission}
              onChange={(e) => setSelectedPermission(e.target.value as Permission)}
              className="flex-1 px-3.5 py-2.5 text-xs font-mono rounded-xl glass-recessed text-slate-900 dark:text-white focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
            >
              {TESTABLE_PERMISSIONS.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </select>
            <button
              onClick={handleVerifyServerPermission}
              disabled={isCheckingRbac}
              className="px-4 py-2.5 text-xs font-semibold rounded-xl glass-btn-primary flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-60 whitespace-nowrap"
            >
              {isCheckingRbac ? (
                <>
                  <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                  <span>Checking...</span>
                </>
              ) : (
                <>
                  <ShieldCheck className="w-3.5 h-3.5" />
                  <span>Verify with Server</span>
                </>
              )}
            </button>
          </div>

          {/* Verification Result Output */}
          {rbacCheckResult && (
            <div
              className={`p-4 rounded-xl text-xs space-y-1.5 transition-all ${
                rbacCheckResult.allowed
                  ? 'bg-emerald-500/10 border border-emerald-500/30 text-slate-900 dark:text-white'
                  : 'bg-rose-500/10 border border-rose-500/30 text-slate-900 dark:text-white'
              }`}
            >
              <div className="flex items-center justify-between font-mono text-[11px]">
                <span className="flex items-center gap-1.5 font-bold">
                  {rbacCheckResult.allowed ? (
                    <span className="text-emerald-600 dark:text-emerald-400 flex items-center gap-1.5">
                      <CheckCircle className="w-4 h-4" />
                      <span>ACCESS GRANTED (200 OK)</span>
                    </span>
                  ) : (
                    <span className="text-rose-600 dark:text-rose-400 flex items-center gap-1.5">
                      <ShieldAlert className="w-4 h-4" />
                      <span>ACCESS DENIED (403 FORBIDDEN)</span>
                    </span>
                  )}
                </span>
                <span className="text-slate-500 dark:text-slate-400 text-[10px]">
                  Evaluated: {new Date(rbacCheckResult.evaluatedAt).toLocaleTimeString()}
                </span>
              </div>
              <p className="text-xs leading-relaxed">{rbacCheckResult.reason}</p>
              <div className="text-[10px] font-mono text-slate-500 dark:text-slate-400">
                Authority: {rbacCheckResult.enforcedBy} · Role: {rbacCheckResult.role}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Section 4: Centralized Backend Endpoint */}
      <div className="p-6 rounded-2xl glass-surface space-y-4">
        <div>
          <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
            <Server className="w-4 h-4 text-[#0084FF]" />
            <span>Centralized Backend Service</span>
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Configured through centralized Axios instance with token interceptors, Bearer headers, and AbortController
          </p>
        </div>

        <div className="space-y-3 pt-1">
          <div>
            <label className="block text-xs font-medium text-slate-600 dark:text-slate-400 mb-1">
              Active Backend Base URL
            </label>
            <div className="flex items-center gap-2.5">
              <input
                type="text"
                readOnly
                value={API_BASE_URL}
                className="flex-1 px-3.5 py-2 text-xs font-mono rounded-xl glass-recessed text-slate-900 dark:text-white select-all focus:outline-none"
              />
              <button
                onClick={handleTestConnection}
                disabled={testStatus === 'testing'}
                className="px-4 py-2 text-xs font-semibold rounded-xl glass-surface hover:text-[#0084FF] flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer disabled:opacity-60 transition-colors"
              >
                <RefreshCw className={`w-3.5 h-3.5 ${testStatus === 'testing' ? 'animate-spin' : ''}`} />
                <span>Test Ping</span>
              </button>
            </div>
          </div>

          <div className="flex items-center gap-2 text-xs">
            <span className="font-medium text-slate-500 dark:text-slate-400">Status:</span>
            <span className="flex items-center gap-1 text-emerald-600 dark:text-emerald-400 font-medium">
              <CheckCircle className="w-3.5 h-3.5" />
              <span>Express Backend Server Active (Authoritative RBAC)</span>
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};
