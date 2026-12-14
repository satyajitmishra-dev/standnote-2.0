import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  ListTodo,
  ShieldCheck,
  Search,
  Sparkles,
  ArrowRight,
  Volume2,
  Users,
} from 'lucide-react';

export const FeaturesPage: React.FC = () => {
  const featureList = [
    {
      title: 'Automated Multi-Speaker Diarization',
      description:
        'Upload recordings in MP3, WAV, M4A, or MP4 formats. Acoustic intelligence identifies distinct voices, generates millisecond-accurate timestamps, and synchronizes dialogue directly with audio playback.',
      icon: Users,
      highlights: ['Speaker identification', 'Click-to-seek playback', 'Timeline synchronization'],
    },
    {
      title: 'Executive Briefs & Meeting Summaries',
      description:
        'StandNote distills complex, multi-hour meetings into crisp executive summaries. Quickly review core themes, consensus points, and pending discussion items without reading pages of transcripts.',
      icon: Sparkles,
      highlights: ['Editorial typography', 'Structured key takeaways', 'Zero hallucination distillation'],
    },
    {
      title: 'Decision Extraction & Actionable Deliverables',
      description:
        'Never lose track of what your team agreed on. Every formal decision is captured in a dedicated decision log, and actionable tasks are mapped directly to owners with clear deadlines.',
      icon: ListTodo,
      highlights: ['Automated task assignment', 'Due date tracking', 'Action item checklist'],
    },
    {
      title: 'Synchronized Scrub-to-Seek Audio Playback',
      description:
        'Click any sentence in the transcript or any extracted action item to immediately jump the audio player to that exact second. Control playback speed and verify context with zero friction.',
      icon: Volume2,
      highlights: ['Instant timestamp seeking', 'Variable playback speed', 'Audio waveform visualizer'],
    },
    {
      title: 'Full-Text Meeting Knowledge Base & Search',
      description:
        'Search across all past recordings in your workspace. Find exact quotes, architectural decisions, and customer requests across months of team discussions in milliseconds.',
      icon: Search,
      highlights: ['Workspace-wide search', 'Speaker filtering', 'Fast quote retrieval'],
    },
    {
      title: 'Role-Aware Multi-Tenant Workspaces',
      description:
        'Enterprise multi-tenant isolation ensures sensitive executive sessions remain strictly private. Dedicated permission profiles for Owner, Admin, and Member roles protect organization data.',
      icon: ShieldCheck,
      highlights: ['Role-based access control', 'Workspace data isolation', 'Zero AI training on your data'],
    },
  ];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 sm:py-16 space-y-12 sm:space-y-16">
      {/* Header */}
      <div className="max-w-3xl space-y-4">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
          Platform Capabilities
        </div>
        <h1 className="font-heading text-3xl sm:text-5xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
          Meeting intelligence built for modern teams
        </h1>
        <p className="text-sm sm:text-base text-[#667085] dark:text-[#94A3B8] leading-relaxed">
          StandNote 2.0 combines automated diarization, intelligent synthesis, and secure team collaboration into one cohesive Liquid Glass workspace.
        </p>
      </div>

      {/* Feature Deep Dive Grid in Liquid Glass */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6 sm:gap-8">
        {featureList.map((f, idx) => {
          const Icon = f.icon;
          return (
            <div
              key={idx}
              className="glass-card-interactive p-5 sm:p-8 space-y-4"
            >
              <div className="w-11 h-11 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                <Icon className="w-5 h-5" />
              </div>
              <h2 className="text-lg font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                {f.title}
              </h2>
              <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                {f.description}
              </p>
              <div className="pt-2 flex flex-wrap gap-2">
                {f.highlights.map((h, hIdx) => (
                  <span
                    key={hIdx}
                    className="glass-recessed text-[11px] font-mono px-3 py-1 text-[#667085] dark:text-[#94A3B8]"
                  >
                    {h}
                  </span>
                ))}
              </div>
            </div>
          );
        })}
      </div>

      {/* CTA Bottom in Liquid Glass */}
      <div className="glass-elevated p-8 sm:p-10 rounded-2xl flex flex-col sm:flex-row items-center justify-between gap-6 shadow-xl">
        <div className="space-y-1 text-center sm:text-left">
          <h3 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            Ready to upgrade your team's meetings?
          </h3>
          <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
            Start free today with no credit card required.
          </p>
        </div>
        <NavLink
          to="/register"
          className="glass-btn-primary flex items-center gap-2 px-6 py-3.5 text-xs whitespace-nowrap"
        >
          <span>Start Taking Smarter Notes</span>
          <ArrowRight className="w-4 h-4 stroke-[2.5]" />
        </NavLink>
      </div>
    </div>
  );
};
