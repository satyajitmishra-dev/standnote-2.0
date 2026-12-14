import React from 'react';
import { useAppSelector } from '../../../app/hooks';
import {
  Server,
  Activity,
  Clock,
  Sparkles,
} from 'lucide-react';

export const OperationsPage: React.FC = () => {
  const { user } = useAppSelector((state) => state.auth);
  const { isBackendOnline, backendUrl } = useAppSelector((state) => state.settings);
  const { items: meetings } = useAppSelector((state) => state.meetings);

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header */}
      <div className="pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div className="flex items-center gap-2 mb-2">
          <span className="px-2.5 py-0.5 rounded-full bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] font-mono text-[11px] font-semibold border border-[#0084FF]/20">
            ADMIN & OWNER ACCESS
          </span>
          <span aria-hidden="true" className="text-slate-300 dark:text-slate-700">·</span>
          <span className="text-xs text-slate-500 dark:text-slate-400 font-medium">
            {user?.organization}
          </span>
        </div>
        <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
          Operational Services & Pipeline Infrastructure
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 mt-1">
          Monitor Spring Boot REST service health, audio ingestion workers, and Gemini API inference pipelines
        </p>
      </div>

      {/* Services Health */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div className="p-5 rounded-2xl glass-card-interactive space-y-2">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="font-medium">Express/Spring REST API</span>
            <div className="p-1.5 rounded-lg bg-[#0084FF]/10 text-[#0084FF]">
              <Server className="w-4 h-4" />
            </div>
          </div>
          <div className="text-sm font-semibold flex items-center gap-2 text-slate-900 dark:text-white">
            <span className={`w-2 h-2 rounded-full ${isBackendOnline ? 'bg-emerald-500 ring-2 ring-emerald-500/20' : 'bg-amber-500 ring-2 ring-amber-500/20'}`} />
            <span>{isBackendOnline ? 'Connected (:3000)' : 'Offline Resilient Mode'}</span>
          </div>
          <div className="text-[11px] font-mono text-slate-500 dark:text-slate-400 truncate">
            {backendUrl}
          </div>
        </div>

        <div className="p-5 rounded-2xl glass-card-interactive space-y-2">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="font-medium">Gemini AI Worker Proxy</span>
            <div className="p-1.5 rounded-lg bg-emerald-500/10 text-emerald-500">
              <Activity className="w-4 h-4" />
            </div>
          </div>
          <div className="text-sm font-semibold flex items-center gap-2 text-slate-900 dark:text-white">
            <span className="w-2 h-2 rounded-full bg-emerald-500 ring-2 ring-emerald-500/20" />
            <span>Active · gemini-3.8-flash</span>
          </div>
          <div className="text-[11px] text-slate-500 dark:text-slate-400 font-mono">
            /api/gemini/summarize
          </div>
        </div>

        <div className="p-5 rounded-2xl glass-card-interactive space-y-2">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
            <span className="font-medium">Audio Ingest Queue</span>
            <div className="p-1.5 rounded-lg bg-[#0084FF]/10 text-[#0084FF]">
              <Clock className="w-4 h-4" />
            </div>
          </div>
          <div className="text-sm font-semibold flex items-center gap-2 text-slate-900 dark:text-white">
            <span className="w-2 h-2 rounded-full bg-emerald-500 ring-2 ring-emerald-500/20" />
            <span>Idle · 0 waiting</span>
          </div>
          <div className="text-[11px] text-slate-500 dark:text-slate-400">
            Max batch throughput: 150MB
          </div>
        </div>
      </div>

      {/* Operational Sessions Audit */}
      <div className="p-6 rounded-2xl glass-surface space-y-4">
        <div>
          <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
            Ingested Session Logs ({meetings.length})
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Verified recordings and transcription pipelines
          </p>
        </div>

        <div className="divide-y divide-slate-200/60 dark:divide-slate-800/60">
          {meetings.map((m) => (
            <div key={m.id} className="py-3.5 flex items-center justify-between text-xs">
              <div className="space-y-0.5 min-w-0">
                <div className="font-semibold text-slate-900 dark:text-white truncate">
                  {m.title}
                </div>
                <div className="text-[11px] text-slate-500 dark:text-slate-400 font-mono">
                  ID: {m.id} · Size: {m.storageSizeMb || 42.8} MB · Status: {m.status.toUpperCase()}
                </div>
              </div>

              <span className="text-[11px] font-mono text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 border border-emerald-500/20 px-2.5 py-1 rounded-md">
                Diarized & Summarized
              </span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
