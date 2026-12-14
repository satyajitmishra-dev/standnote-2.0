import React from 'react';
import { useAppSelector } from '../../../app/hooks';
import {
  Activity,
  Clock,
  Sparkles,
  CheckCircle2,
} from 'lucide-react';

export const OperationsPage: React.FC = () => {
  const { user } = useAppSelector((state) => state.auth);
  const { isBackendOnline } = useAppSelector((state) => state.settings);
  const { items: meetings } = useAppSelector((state) => state.meetings);

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header */}
      <div className="pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div className="flex flex-wrap items-center gap-2 mb-2">
          <span className="px-2.5 py-0.5 rounded-full bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] font-mono text-[11px] font-semibold border border-[#0084FF]/20">
            WORKSPACE ACTIVITY
          </span>
          <span aria-hidden="true" className="text-slate-300 dark:text-slate-700">·</span>
          <span className="text-xs text-slate-500 dark:text-slate-400 font-medium">
            {user?.organization}
          </span>
        </div>
        <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
          Meeting Processing &amp; Workspace Status
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 mt-1">
          Overview of workspace availability, automated transcription, and meeting note generation.
        </p>
      </div>

      {/* Workspace Status Summary */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div className="p-5 rounded-2xl glass-card-interactive space-y-2">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="font-medium">Workspace Service</span>
            <div className="p-1.5 rounded-lg bg-[#0084FF]/10 text-[#0084FF]">
              <CheckCircle2 className="w-4 h-4" />
            </div>
          </div>
          <div className="text-sm font-semibold flex items-center gap-2 text-slate-900 dark:text-white">
            <span className={`w-2 h-2 rounded-full ${isBackendOnline ? 'bg-emerald-500 ring-2 ring-emerald-500/20' : 'bg-amber-500 ring-2 ring-amber-500/20'}`} />
            <span>{isBackendOnline ? 'Operational' : 'Reconnecting'}</span>
          </div>
          <div className="text-[11px] text-slate-500 dark:text-slate-400">
            Encrypted workspace sessions active
          </div>
        </div>

        <div className="p-5 rounded-2xl glass-card-interactive space-y-2">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="font-medium">AI Note Generation</span>
            <div className="p-1.5 rounded-lg bg-emerald-500/10 text-emerald-500">
              <Sparkles className="w-4 h-4" />
            </div>
          </div>
          <div className="text-sm font-semibold flex items-center gap-2 text-slate-900 dark:text-white">
            <span className="w-2 h-2 rounded-full bg-emerald-500 ring-2 ring-emerald-500/20" />
            <span>Automatic Pipeline Ready</span>
          </div>
          <div className="text-[11px] text-slate-500 dark:text-slate-400">
            Transcript, summary, decisions &amp; tasks
          </div>
        </div>

        <div className="p-5 rounded-2xl glass-card-interactive space-y-2">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="font-medium">Recorded Sessions</span>
            <div className="p-1.5 rounded-lg bg-[#0084FF]/10 text-[#0084FF]">
              <Clock className="w-4 h-4" />
            </div>
          </div>
          <div className="text-sm font-semibold flex items-center gap-2 text-slate-900 dark:text-white">
            <Activity className="w-4 h-4 text-[#0084FF]" />
            <span>{meetings.length} Meetings in Vault</span>
          </div>
          <div className="text-[11px] text-slate-500 dark:text-slate-400">
            Synced to your organization workspace
          </div>
        </div>
      </div>

      {/* Recent Sessions */}
      <div className="p-6 rounded-2xl glass-surface space-y-4">
        <div>
          <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
            Workspace Meetings ({meetings.length})
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Recent meeting recordings and processing states
          </p>
        </div>

        <div className="divide-y divide-slate-200/60 dark:divide-slate-800/60">
          {meetings.map((m) => (
            <div key={m.id} className="py-3.5 flex items-center justify-between gap-3 text-xs">
              <div className="min-w-0">
                <div className="font-semibold text-slate-900 dark:text-white truncate">{m.title}</div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400 font-mono mt-0.5">
                  {new Date(m.date).toLocaleDateString()}
                </div>
              </div>
              <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold uppercase tracking-wide bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] shrink-0">
                {m.status}
              </span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
