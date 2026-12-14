import React, { useState } from 'react';
import {
  FileText,
  CheckCircle2,
  ListTodo,
  MessageSquare,
  Play,
  Volume2,
  Calendar,
  Clock,
  Users,
  Check,
} from 'lucide-react';

type TabKey = 'summary' | 'decisions' | 'actions' | 'transcript';

export const ProductPreviewCard: React.FC = () => {
  const [activeTab, setActiveTab] = useState<TabKey>('summary');
  const [isPlaying, setIsPlaying] = useState(false);
  const [activeTimestamp, setActiveTimestamp] = useState('02:14');

  const tabs: Array<{ id: TabKey; label: string; icon: React.ElementType; count?: number }> = [
    { id: 'summary', label: 'Executive Brief', icon: FileText },
    { id: 'decisions', label: 'Key Decisions', icon: CheckCircle2, count: 3 },
    { id: 'actions', label: 'Action Items', icon: ListTodo, count: 4 },
    { id: 'transcript', label: 'Diarized Transcript', icon: MessageSquare },
  ];

  return (
    <div className="glass-elevated rounded-2xl p-5 sm:p-8 space-y-6 relative overflow-hidden transition-colors">
      {/* Soft internal gradient ambient glow */}
      <div
        className="absolute top-0 right-0 w-80 h-80 rounded-full opacity-20 pointer-events-none blur-3xl"
        style={{
          background: 'radial-gradient(circle, #319AFF 0%, rgba(96, 177, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />

      {/* Top Banner / Meeting Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-5 border-b border-black/5 dark:border-white/10">
        <div className="space-y-1 min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold tracking-wide uppercase bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] border border-[#0084FF]/15">
              Sprint 14 Review
            </span>
            <span className="text-xs text-[#667085] dark:text-[#94A3B8] flex items-center gap-1">
              <Calendar className="w-3.5 h-3.5" />
              Today, 10:30 AM
            </span>
            <span className="text-xs text-[#667085] dark:text-[#94A3B8] flex items-center gap-1">
              <Clock className="w-3.5 h-3.5" />
              42m 18s
            </span>
          </div>
          <h3 className="font-heading text-xl sm:text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            Q2 Architecture & Roadmap Alignment
          </h3>
        </div>

        {/* Audio Player Strip */}
        <div className="flex items-center gap-3 glass-surface px-4 py-2.5 rounded-xl">
          <button
            onClick={() => setIsPlaying(!isPlaying)}
            aria-label={isPlaying ? 'Pause preview audio' : 'Play preview audio'}
            className="w-8 h-8 rounded-lg bg-[#0084FF] text-white flex items-center justify-center hover:scale-105 active:scale-95 transition-all shadow-md"
          >
            {isPlaying ? (
              <span className="block w-2.5 h-2.5 bg-white rounded-xs" />
            ) : (
              <Play className="w-3.5 h-3.5 ml-0.5 fill-current" />
            )}
          </button>
          <div className="space-y-1">
            <div className="flex items-center justify-between text-[11px] font-mono text-[#667085] dark:text-[#94A3B8] gap-3">
              <span className="text-[#0084FF] dark:text-[#60B1FF] font-semibold">{activeTimestamp}</span>
              <span>42:18</span>
            </div>
            <div className="w-28 sm:w-36 h-1.5 bg-black/10 dark:bg-white/15 rounded-full overflow-hidden">
              <div
                className="h-full bg-gradient-to-r from-[#0084FF] to-[#60B1FF] transition-all duration-300"
                style={{ width: isPlaying ? '38%' : '24%' }}
              />
            </div>
          </div>
          <Volume2 className="w-4 h-4 text-[#667085] dark:text-[#94A3B8] shrink-0" />
        </div>
      </div>

      {/* Attendees Bar */}
      <div className="flex items-center gap-3 text-xs text-[#667085] dark:text-[#94A3B8]">
        <Users className="w-3.5 h-3.5 text-[#0084FF] dark:text-[#60B1FF] shrink-0" />
        <span className="font-medium text-[#171B2B] dark:text-[#F8FAFC]">Attendees (3):</span>
        <div className="flex flex-wrap items-center gap-1.5">
          <span className="px-2 py-0.5 rounded-md glass-surface">
            Alex Rivera (Lead)
          </span>
          <span className="px-2 py-0.5 rounded-md glass-surface">
            Maya Chen (Design)
          </span>
          <span className="px-2 py-0.5 rounded-md glass-surface">
            Liam Patel (Backend)
          </span>
        </div>
      </div>

      {/* Tab Navigation in Liquid Glass */}
      <div className="flex flex-wrap gap-2 border-b border-black/5 dark:border-white/10 pb-3">
        {tabs.map((tab) => {
          const Icon = tab.icon;
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              className={`min-h-[44px] flex items-center gap-2 px-3.5 sm:px-4 py-2 rounded-xl text-xs font-semibold transition-all ${
                isActive
                  ? 'bg-[#0084FF] text-white shadow-md'
                  : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC] glass-surface hover:border-[#0084FF]/25'
              }`}
            >
              <Icon className="w-3.5 h-3.5" />
              <span>{tab.label}</span>
              {tab.count !== undefined && (
                <span
                  className={`text-[10px] px-1.5 py-0.2 rounded-full font-bold ${
                    isActive ? 'bg-white/25 text-white' : 'bg-black/5 dark:bg-white/10'
                  }`}
                >
                  {tab.count}
                </span>
              )}
            </button>
          );
        })}
      </div>

      {/* Tab Content Canvas */}
      <div className="min-h-[220px]">
        {/* Tab 1: Executive Brief */}
        {activeTab === 'summary' && (
          <div className="glass-recessed p-5 rounded-xl space-y-4 animate-in fade-in-50 duration-200">
            <div className="space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-[#0084FF] dark:text-[#60B1FF]">
                Core Discussion Synthesis
              </h4>
              <p className="text-sm text-[#171B2B] dark:text-[#F8FAFC] leading-relaxed">
                The squad confirmed adopting the new Liquid Glass design architecture across all public
                touchpoints. Engineering validated zero-retention privacy protocols and aligned on shipping
                the India-first INR pricing structure by sprint end.
              </p>
            </div>

            <div className="pt-2 border-t border-black/5 dark:border-white/10 grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div className="p-3 rounded-lg glass-surface space-y-1">
                <span className="font-semibold text-[#0084FF] dark:text-[#60B1FF] block">
                  Primary Agreement
                </span>
                <span className="text-[#667085] dark:text-[#94A3B8]">
                  Deploy transparent INR pricing with monthly & annual options for Indian squads.
                </span>
              </div>
              <div className="p-3 rounded-lg glass-surface space-y-1">
                <span className="font-semibold text-[#0084FF] dark:text-[#60B1FF] block">
                  Next Milestone
                </span>
                <span className="text-[#667085] dark:text-[#94A3B8]">
                  Beta release scheduled for team test suites by Friday 5:00 PM IST.
                </span>
              </div>
            </div>
          </div>
        )}

        {/* Tab 2: Key Decisions */}
        {activeTab === 'decisions' && (
          <div className="glass-recessed p-5 rounded-xl space-y-3 animate-in fade-in-50 duration-200">
            <div className="flex items-start gap-3 p-3.5 rounded-lg glass-surface">
              <div className="w-5 h-5 rounded-full bg-[#16A34A]/15 text-[#16A34A] dark:text-[#22C55E] flex items-center justify-center shrink-0 mt-0.5">
                <Check className="w-3 h-3 stroke-[3]" />
              </div>
              <div>
                <p className="text-xs sm:text-sm font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                  Standardize on INR currency with localized en-IN number formatting
                </p>
                <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-0.5">
                  Prioritize Indian SaaS founders and squads with transparent ₹1,999 / seat pricing.
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3 p-3.5 rounded-lg glass-surface">
              <div className="w-5 h-5 rounded-full bg-[#16A34A]/15 text-[#16A34A] dark:text-[#22C55E] flex items-center justify-center shrink-0 mt-0.5">
                <Check className="w-3 h-3 stroke-[3]" />
              </div>
              <div>
                <p className="text-xs sm:text-sm font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                  Enforce zero LLM training retention on user meeting audio
                </p>
                <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-0.5">
                  Customer audio recordings and transcripts are permanently excluded from model training.
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3 p-3.5 rounded-lg glass-surface">
              <div className="w-5 h-5 rounded-full bg-[#16A34A]/15 text-[#16A34A] dark:text-[#22C55E] flex items-center justify-center shrink-0 mt-0.5">
                <Check className="w-3 h-3 stroke-[3]" />
              </div>
              <div>
                <p className="text-xs sm:text-sm font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                  Implement server-authoritative role-based access control
                </p>
                <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-0.5">
                  All workspace operations require backend permission validation for Owner, Admin, and Member.
                </p>
              </div>
            </div>
          </div>
        )}

        {/* Tab 3: Action Items */}
        {activeTab === 'actions' && (
          <div className="glass-recessed p-5 rounded-xl space-y-2.5 animate-in fade-in-50 duration-200">
            {[
              {
                task: 'Publish updated India pricing table with monthly & annual toggle',
                owner: 'Maya Chen',
                due: 'Tomorrow',
                status: 'In Progress',
                statusColor: 'bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF]',
              },
              {
                task: 'Refactor audio scrub-to-seek timestamp seeking in React player',
                owner: 'Liam Patel',
                due: 'Thursday',
                status: 'Ready for Review',
                statusColor: 'bg-[#16A34A]/10 text-[#16A34A] dark:text-[#22C55E]',
              },
              {
                task: 'Set up end-to-end integration tests for multi-tenant workspace isolation',
                owner: 'Alex Rivera',
                due: 'Friday',
                status: 'Planned',
                statusColor: 'bg-black/5 dark:bg-white/10 text-[#667085] dark:text-[#94A3B8]',
              },
              {
                task: 'Configure transactional notifications for newly assigned meeting tasks',
                owner: 'Liam Patel',
                due: 'Next Monday',
                status: 'Planned',
                statusColor: 'bg-black/5 dark:bg-white/10 text-[#667085] dark:text-[#94A3B8]',
              },
            ].map((item, idx) => (
              <div
                key={idx}
                className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-3 rounded-lg glass-surface hover:border-[#0084FF]/25 transition-colors"
              >
                <div className="flex items-center gap-2.5">
                  <div className="w-4 h-4 rounded border border-[#0084FF]/40 flex items-center justify-center shrink-0">
                    <Check className="w-2.5 h-2.5 text-[#0084FF] opacity-0 hover:opacity-100" />
                  </div>
                  <span className="text-xs sm:text-sm font-medium text-[#171B2B] dark:text-[#F8FAFC]">
                    {item.task}
                  </span>
                </div>
                <div className="flex items-center gap-3 text-xs shrink-0 pl-6 sm:pl-0">
                  <span className="text-[#667085] dark:text-[#94A3B8]">
                    {item.owner} · Due {item.due}
                  </span>
                  <span className={`px-2 py-0.5 rounded-full text-[10px] font-semibold ${item.statusColor}`}>
                    {item.status}
                  </span>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Tab 4: Diarized Transcript */}
        {activeTab === 'transcript' && (
          <div className="glass-recessed p-5 rounded-xl space-y-3 animate-in fade-in-50 duration-200">
            <div
              onClick={() => setActiveTimestamp('01:15')}
              className="p-3 rounded-lg glass-surface hover:border-[#0084FF]/30 cursor-pointer transition-colors space-y-1"
            >
              <div className="flex items-center justify-between text-xs">
                <span className="font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  Alex Rivera (Lead)
                </span>
                <span className="font-mono text-[11px] text-[#667085] dark:text-[#94A3B8]">01:15</span>
              </div>
              <p className="text-xs text-[#171B2B] dark:text-[#F8FAFC] leading-relaxed">
                "Welcome everyone. Today we are standardizing the Liquid Glass interface for StandNote 2.0.
                Let's ensure the audio timeline links directly with every extracted decision."
              </p>
            </div>

            <div
              onClick={() => setActiveTimestamp('02:14')}
              className="p-3 rounded-lg glass-surface border-l-2 border-[#0084FF] cursor-pointer transition-colors space-y-1 shadow-sm"
            >
              <div className="flex items-center justify-between text-xs">
                <span className="font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  Maya Chen (Design)
                </span>
                <span className="font-mono text-[11px] text-[#0084FF] dark:text-[#60B1FF] font-semibold">
                  02:14 (Active)
                </span>
              </div>
              <p className="text-xs text-[#171B2B] dark:text-[#F8FAFC] leading-relaxed">
                "Exactly. When a teammate clicks an action item or decision in the summary, the player should
                automatically seek to that exact second so nobody wastes time re-listening to an entire hour."
              </p>
            </div>

            <div
              onClick={() => setActiveTimestamp('03:40')}
              className="p-3 rounded-lg glass-surface hover:border-[#0084FF]/30 cursor-pointer transition-colors space-y-1"
            >
              <div className="flex items-center justify-between text-xs">
                <span className="font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  Liam Patel (Backend)
                </span>
                <span className="font-mono text-[11px] text-[#667085] dark:text-[#94A3B8]">03:40</span>
              </div>
              <p className="text-xs text-[#171B2B] dark:text-[#F8FAFC] leading-relaxed">
                "The diarization intervals deliver speaker offsets in milliseconds, so seeking is instant."
              </p>
            </div>
          </div>
        )}
      </div>

      {/* Subtle Bottom Note */}
      <div className="flex items-center justify-between text-[11px] text-[#667085] dark:text-[#94A3B8] pt-1 border-t border-black/5 dark:border-white/10">
        <span>Click tabs or timestamps to interact with the live meeting brief</span>
        <span className="font-medium text-[#0084FF] dark:text-[#60B1FF]">Interactive Liquid Glass Preview</span>
      </div>
    </div>
  );
};
