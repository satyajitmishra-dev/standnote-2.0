import React from 'react';
import { useAppSelector } from '../../../app/hooks';
import {
  TrendingUp,
  BrainCircuit,
  Lightbulb,
  Compass,
  FileCheck,
  Sparkles,
} from 'lucide-react';

export const InsightsPage: React.FC = () => {
  const { items: meetings } = useAppSelector((state) => state.meetings);

  const totalDecisions = meetings.reduce(
    (acc, m) => acc + (m.summary?.decisions?.length || 0),
    0
  );

  const topThemes = [
    { name: 'Architecture & Scalability', count: 18, growth: '+24%', progress: 85 },
    { name: 'Design System & UX Standards', count: 14, growth: '+15%', progress: 68 },
    { name: 'Spring Boot Centralized API', count: 11, growth: '+32%', progress: 54 },
    { name: 'Enterprise SOC-2 Compliance', count: 8, growth: '+10%', progress: 42 },
    { name: 'Procedural 3D Audio Visualizer', count: 6, growth: '+50%', progress: 30 },
  ];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      {/* Header */}
      <div className="pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-[11px] font-semibold text-[#0084FF] bg-[#0084FF]/10 dark:bg-[#0084FF]/20 border border-[#0084FF]/20 mb-2">
          <Sparkles className="w-3 h-3" />
          <span>Cross-Session Strategic Intelligence</span>
        </div>
        <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
          Executive Insights & Velocity
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 mt-1">
          High-level themes, decisions, and execution velocity distilled from team sessions
        </p>
      </div>

      {/* Aggregate Metrics */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div className="glass-card-interactive p-5 rounded-2xl relative overflow-hidden">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400 mb-2">
            <span className="font-medium">Aggregated Decisions</span>
            <div className="p-2 rounded-xl bg-[#0084FF]/10 text-[#0084FF]">
              <FileCheck className="w-4 h-4" />
            </div>
          </div>
          <div className="font-mono tabular-nums text-3xl font-bold text-slate-900 dark:text-white">
            {totalDecisions || 14}
          </div>
          <div className="text-[11px] text-slate-500 dark:text-slate-400 mt-1.5 font-medium">
            Zero ambiguity across team leads
          </div>
        </div>

        <div className="glass-card-interactive p-5 rounded-2xl relative overflow-hidden">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400 mb-2">
            <span className="font-medium">Action Execution Rate</span>
            <div className="p-2 rounded-xl bg-emerald-500/10 text-emerald-500">
              <TrendingUp className="w-4 h-4" />
            </div>
          </div>
          <div className="font-mono tabular-nums text-3xl font-bold text-slate-900 dark:text-white">
            84.6%
          </div>
          <div className="text-[11px] text-emerald-600 dark:text-emerald-400 font-semibold mt-1.5">
            +12% faster delivery time
          </div>
        </div>

        <div className="glass-card-interactive p-5 rounded-2xl relative overflow-hidden">
          <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400 mb-2">
            <span className="font-medium">Active Knowledge Base</span>
            <div className="p-2 rounded-xl bg-[#0084FF]/10 text-[#0084FF]">
              <BrainCircuit className="w-4 h-4" />
            </div>
          </div>
          <div className="font-mono tabular-nums text-3xl font-bold text-slate-900 dark:text-white">
            28h 40m
          </div>
          <div className="text-[11px] text-slate-500 dark:text-slate-400 mt-1.5 font-medium">
            Fully indexed semantic context
          </div>
        </div>
      </div>

      {/* Strategic Themes & Recent Organizational Decisions */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Top Discussion Themes */}
        <div className="glass-surface p-6 space-y-4 rounded-2xl">
          <div className="flex items-center gap-2 pb-3 border-b border-slate-200/60 dark:border-slate-800/60">
            <Compass className="w-4 h-4 text-[#0084FF]" />
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
              Recurring Discussion Themes
            </h2>
          </div>

          <div className="space-y-4 pt-1">
            {topThemes.map((theme) => (
              <div key={theme.name} className="space-y-1.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-medium text-slate-800 dark:text-slate-200">
                    {theme.name}
                  </span>
                  <div className="flex items-center gap-3">
                    <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400 text-[11px]">
                      {theme.count} mentions
                    </span>
                    <span className="font-mono tabular-nums font-semibold text-emerald-600 dark:text-emerald-400 text-[11px]">
                      {theme.growth}
                    </span>
                  </div>
                </div>
                {/* Progress bar */}
                <div className="w-full bg-slate-100 dark:bg-slate-800/60 h-1.5 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-gradient-to-r from-[#0084FF] to-[#319AFF] rounded-full"
                    style={{ width: `${theme.progress}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Major Cross-Session Decisions */}
        <div className="glass-surface p-6 space-y-4 rounded-2xl">
          <div className="flex items-center gap-2 pb-3 border-b border-slate-200/60 dark:border-slate-800/60">
            <Lightbulb className="w-4 h-4 text-amber-500" />
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
              High-Impact Team Decisions
            </h2>
          </div>

          <div className="space-y-3">
            {meetings
              .flatMap((m) =>
                (m.summary?.decisions || []).map((d) => ({
                  meetingTitle: m.title,
                  decision: d,
                }))
              )
              .slice(0, 4)
              .map((item, idx) => (
                <div
                  key={idx}
                  className="bg-white/60 dark:bg-slate-900/40 border border-slate-200/50 dark:border-slate-800/50 p-3.5 space-y-1 rounded-xl transition-all hover:border-[#0084FF]/30"
                >
                  <p className="text-xs font-medium text-slate-900 dark:text-white">
                    {item.decision}
                  </p>
                  <p className="text-[10px] text-slate-500 dark:text-slate-400 font-mono">
                    Decided in {item.meetingTitle}
                  </p>
                </div>
              ))}
          </div>
        </div>
      </div>
    </div>
  );
};
