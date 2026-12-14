import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Upload,
  Brain,
  FileCheck2,
  ArrowRight,
  Sparkles,
  Users,
} from 'lucide-react';

export const HowItWorksPage: React.FC = () => {
  const steps = [
    {
      number: '01',
      title: 'Capture or Upload Meeting Audio',
      summary: 'Drop your recorded meetings directly into StandNote.',
      detail:
        'Supports standard audio and video recordings including MP3, WAV, M4A, and MP4 from Zoom, Google Meet, Microsoft Teams, and Slack huddles. Files are uploaded securely with instant validation.',
      icon: Upload,
    },
    {
      number: '02',
      title: 'Automated Multi-Speaker Diarization',
      summary: 'Conversations are accurately transcribed and separated by speaker.',
      detail:
        'Acoustic intelligence identifies distinct voices and associates each dialogue segment with precise millisecond timestamps. Jump directly to any participant’s contribution with click-to-seek playback.',
      icon: Users,
    },
    {
      number: '03',
      title: 'Intelligent Synthesis & Decision Extraction',
      summary: 'Conversational noise is eliminated; core takeaways and decisions are isolated.',
      detail:
        'StandNote distills unstructured dialogue into three high-value artifacts: a crisp executive summary, explicit decisions agreed upon by the squad, and open questions that need team resolution.',
      icon: Sparkles,
    },
    {
      number: '04',
      title: 'Trackable Deliverables & Accountability',
      summary: 'Action items are mapped to owners with due dates and completion states.',
      detail:
        'Extracted deliverables appear directly in your workspace action items board. Team members can mark tasks as pending, in-progress, or completed, ensuring meeting follow-through is effortless.',
      icon: FileCheck2,
    },
  ];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 sm:py-16 space-y-12 sm:space-y-16">
      {/* Header */}
      <div className="max-w-3xl space-y-4">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
          Execution Blueprint
        </div>
        <h1 className="font-heading text-3xl sm:text-5xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
          How StandNote Works
        </h1>
        <p className="text-sm sm:text-base text-[#667085] dark:text-[#94A3B8] leading-relaxed">
          Four straightforward steps from raw conversation to accountable action items. No complex manual prompt tuning.
        </p>
      </div>

      {/* Steps List in Liquid Glass */}
      <div className="space-y-6">
        {steps.map((step, idx) => {
          const Icon = step.icon;
          return (
            <div
              key={idx}
              className="glass-card-interactive p-5 sm:p-8 flex flex-col md:flex-row items-start gap-5 sm:gap-6"
            >
              <div className="flex items-center gap-4 shrink-0">
                <span className="font-mono text-3xl font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  {step.number}
                </span>
                <div className="glass-recessed w-12 h-12 flex items-center justify-center text-[#0084FF] dark:text-[#60B1FF]">
                  <Icon className="w-6 h-6" />
                </div>
              </div>

              <div className="space-y-2 flex-1">
                <h2 className="font-heading text-lg sm:text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                  {step.title}
                </h2>
                <p className="text-xs font-semibold text-[#0084FF] dark:text-[#60B1FF]">
                  {step.summary}
                </p>
                <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed pt-1">
                  {step.detail}
                </p>
              </div>
            </div>
          );
        })}
      </div>

      {/* Next Step CTA in Liquid Glass */}
      <div className="glass-elevated p-8 sm:p-10 rounded-2xl flex flex-col sm:flex-row items-center justify-between gap-6 shadow-xl">
        <div>
          <h3 className="font-heading text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            Ready to experience smarter meeting notes?
          </h3>
          <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-1">
            Get started free with up to 10 recordings every month.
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
