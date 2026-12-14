import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  ArrowRight,
  ShieldCheck,
  Radio,
  Brain,
  ListTodo,
  Search,
  Volume2,
  Lock,
  UploadCloud,
  FileCheck2,
  Users,
  CheckCircle2,
  Sparkles,
  Layers,
  Clock,
} from 'lucide-react';
import { HeroRotatingHeadline } from '../components/HeroRotatingHeadline';
import { HeroGlassyVisual } from '../components/HeroGlassyVisual';
import { ProductPreviewCard } from '../components/ProductPreviewCard';
import { PricingSection } from '../components/PricingSection';
import { FaqAccordion } from '../components/FaqAccordion';

export const LandingPage: React.FC = () => {
  return (
    <div className="space-y-16 sm:space-y-24 lg:space-y-32 py-2 sm:py-8">
      {/* ======================================================== */}
      {/* 1. HERO SECTION — MAIN VISUAL EXPERIENCE                 */}
      {/* ======================================================== */}
      <section className="relative w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 pt-4 sm:pt-12 lg:pt-14 pb-10 sm:pb-20">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 sm:gap-10 lg:gap-8 items-center">
          {/* Marketing Content (Left on Desktop, Below 3D Visual on Mobile) */}
          <div className="order-2 lg:order-1 lg:col-span-7 space-y-5 sm:space-y-7 z-10 text-center lg:text-left">
            {/* Dynamic Rotating Headline with Fustat Typography */}
            <HeroRotatingHeadline />

            {/* Concise Supporting Paragraph */}
            <p className="text-base sm:text-lg text-[#667085] dark:text-[#94A3B8] max-w-xl leading-relaxed font-normal">
              StandNote turns your meeting recordings into organized transcripts, clear AI
              summaries, important decisions, and actionable next steps—so you can focus on the
              conversation.
            </p>

            {/* Primary & Secondary Call to Actions */}
            <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-4 pt-2">
              <NavLink
                to="/register"
                className="glass-btn-primary flex items-center justify-center gap-2.5 px-7 py-4 text-sm font-semibold shadow-xl hover:shadow-2xl transition-all"
              >
                <span>Get Started</span>
                <div className="w-5 h-5 rounded-full bg-white/20 flex items-center justify-center">
                  <ArrowRight className="w-3 h-3 stroke-[2.5]" />
                </div>
              </NavLink>

              <NavLink
                to="/how-it-works"
                className="glass-btn-secondary px-6 py-4 text-sm font-semibold text-center transition-all"
              >
                Explore How It Works
              </NavLink>
            </div>

            {/* Product Capability Statement (No fabricated reviews or fake metrics) */}
            <div className="pt-2 flex flex-wrap items-center gap-y-2 gap-x-4 text-xs font-medium text-[#667085] dark:text-[#94A3B8]">
              <span className="flex items-center gap-1.5">
                <ShieldCheck className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
                <span>Zero AI model training on your data</span>
              </span>
              <span aria-hidden="true" className="text-black/15 dark:text-white/20">·</span>
              <span>Server-authoritative privacy</span>
              <span aria-hidden="true" className="text-black/15 dark:text-white/20">·</span>
              <span>Instant transcription</span>
            </div>
          </div>

          {/* 3D Glassy Orb Visual (Above Heading on Mobile, Right on Desktop) */}
          <div className="order-1 lg:order-2 lg:col-span-5 relative flex items-center justify-center lg:justify-end">
            <HeroGlassyVisual />
          </div>
        </div>
      </section>

      {/* ======================================================== */}
      {/* 2. PRODUCT VALUE SECTION ("Less time writing. More time doing.") */}
      {/* ======================================================== */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="space-y-12">
          <div className="text-center max-w-2xl mx-auto space-y-3">
            <h2 className="font-heading text-3xl sm:text-4xl lg:text-5xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
              Less time writing. More time doing.
            </h2>
            <p className="text-sm sm:text-base text-[#667085] dark:text-[#94A3B8] leading-relaxed">
              Your meetings contain decisions, ideas, and next steps. StandNote helps you bring them together.
            </p>
          </div>

          {/* 3 Major Capabilities */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="glass-card-interactive p-7 rounded-2xl space-y-3">
              <span className="text-xs font-mono font-bold text-[#0084FF] dark:text-[#60B1FF]">01</span>
              <h3 className="font-heading text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Capture
              </h3>
              <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Bring your meeting recordings from Zoom, Google Meet, Slack, or Teams into one organized workspace.
              </p>
            </div>

            <div className="glass-card-interactive p-7 rounded-2xl space-y-3">
              <span className="text-xs font-mono font-bold text-[#0084FF] dark:text-[#60B1FF]">02</span>
              <h3 className="font-heading text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Understand
              </h3>
              <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Get readable transcripts with multi-speaker diarization and structured executive summaries in seconds.
              </p>
            </div>

            <div className="glass-card-interactive p-7 rounded-2xl space-y-3">
              <span className="text-xs font-mono font-bold text-[#0084FF] dark:text-[#60B1FF]">03</span>
              <h3 className="font-heading text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Act
              </h3>
              <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Keep agreed decisions and follow-up action items within reach, mapped directly to assignees with due dates.
              </p>
            </div>
          </div>

          {/* Interactive Liquid Glass Product Preview */}
          <ProductPreviewCard />
        </div>
      </section>

      {/* ======================================================== */}
      {/* 3. HOW IT WORKS ("From conversation to clarity.")        */}
      {/* ======================================================== */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="border-t border-black/5 dark:border-white/10 pt-16 space-y-12">
          <div className="text-center max-w-2xl mx-auto space-y-3">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
              Three Simple Stages
            </div>
            <h2 className="font-heading text-3xl sm:text-4xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              From conversation to clarity.
            </h2>
            <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8]">
              No complicated bots joining your calls uninvited. Just clean, dependable meeting intelligence.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
            {/* Stage 1 */}
            <div className="glass-card-interactive p-8 rounded-2xl space-y-4">
              <div className="flex items-center justify-between">
                <span className="font-mono text-sm font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  Stage 01
                </span>
                <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                  <UploadCloud className="w-5 h-5" />
                </div>
              </div>
              <h3 className="font-heading text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Upload or record a meeting
              </h3>
              <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Add your audio or video file from Zoom, Google Meet, Microsoft Teams, or Slack huddles.
                Supports MP3, WAV, M4A, and MP4 up to 4 hours.
              </p>
            </div>

            {/* Stage 2 */}
            <div className="glass-card-interactive p-8 rounded-2xl space-y-4">
              <div className="flex items-center justify-between">
                <span className="font-mono text-sm font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  Stage 02
                </span>
                <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                  <Brain className="w-5 h-5" />
                </div>
              </div>
              <h3 className="font-heading text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Review transcript & AI summary
              </h3>
              <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Acoustic diarization identifies different speakers with millisecond timestamps, while the
                intelligence engine extracts executive briefs and core takeaways.
              </p>
            </div>

            {/* Stage 3 */}
            <div className="glass-card-interactive p-8 rounded-2xl space-y-4">
              <div className="flex items-center justify-between">
                <span className="font-mono text-sm font-bold text-[#0084FF] dark:text-[#60B1FF]">
                  Stage 03
                </span>
                <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                  <FileCheck2 className="w-5 h-5" />
                </div>
              </div>
              <h3 className="font-heading text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Track decisions & action items
              </h3>
              <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Review verified decisions, share briefs with teammates, and track action items with clear
                assignees so execution starts immediately after the call.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* ======================================================== */}
      {/* 4. FEATURES SECTION (Varied Liquid Glass Compositions)   */}
      {/* ======================================================== */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="border-t border-black/5 dark:border-white/10 pt-16 space-y-12">
          <div className="text-center max-w-2xl mx-auto space-y-3">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
              Verified Capabilities
            </div>
            <h2 className="font-heading text-3xl sm:text-4xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              Everything important, after every meeting
            </h2>
            <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8]">
              Purpose-built tools designed to eliminate meeting fatigue and preserved lost context.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            <div className="glass-card-interactive p-6 space-y-3">
              <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                <Users className="w-5 h-5" />
              </div>
              <h3 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                Speaker Identification
              </h3>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Distinguishes individual speakers automatically with precise timestamps so you always know
                who said what during key discussions.
              </p>
            </div>

            <div className="glass-card-interactive p-6 space-y-3">
              <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                <Brain className="w-5 h-5" />
              </div>
              <h3 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                Executive AI Summaries
              </h3>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Review an entire 60-minute meeting in two minutes with high-signal narrative summaries that
                highlight context, consensus, and outstanding debates.
              </p>
            </div>

            <div className="glass-card-interactive p-6 space-y-3">
              <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                <ListTodo className="w-5 h-5" />
              </div>
              <h3 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                Decisions & Action Items
              </h3>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Structured decision logs isolate commitments made on the call, while action items are
                automatically paired with owners and deadlines.
              </p>
            </div>

            <div className="glass-card-interactive p-6 space-y-3">
              <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                <Volume2 className="w-5 h-5" />
              </div>
              <h3 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                Scrub-to-Seek Playback
              </h3>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Click any line in the transcript or decision card to immediately play that exact moment in
                the recording. No more scrub hunting.
              </p>
            </div>

            <div className="glass-card-interactive p-6 space-y-3">
              <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                <Search className="w-5 h-5" />
              </div>
              <h3 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                Searchable Meeting History
              </h3>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Search your organization's entire meeting history. Find exact quotes, architectural
                decisions, and past discussions in milliseconds.
              </p>
            </div>

            <div className="glass-card-interactive p-6 space-y-3">
              <div className="w-10 h-10 rounded-xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center">
                <Lock className="w-5 h-5" />
              </div>
              <h3 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                Role-Aware Team Workspaces
              </h3>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8] leading-relaxed">
                Server-authoritative multi-tenant isolation with Owner, Admin, and Member permissions
                ensuring sensitive squad notes remain strictly within your team.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* ======================================================== */}
      {/* 5. INDIA-FIRST PRICING SECTION                           */}
      {/* ======================================================== */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="border-t border-black/5 dark:border-white/10 pt-16">
          <PricingSection showHeader={true} />
        </div>
      </section>

      {/* ======================================================== */}
      {/* 6. TRUSTED CAPABILITY STATEMENT (No fake logos)          */}
      {/* ======================================================== */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="glass-surface p-6 sm:p-10 md:p-12 rounded-3xl border border-black/5 dark:border-white/10 text-center space-y-4">
          <div className="text-xs font-mono font-bold uppercase tracking-widest text-[#0084FF] dark:text-[#60B1FF]">
            Architectural Reliability
          </div>
          <h3 className="font-heading text-2xl sm:text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            Built for clearer conversations and more accountable work.
          </h3>
          <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] max-w-2xl mx-auto leading-relaxed">
            StandNote is designed around data privacy, fast acoustic transcription, and actionable follow-through.
            Your meeting recordings and team notes are strictly isolated and never shared or sold.
          </p>
        </div>
      </section>

      {/* ======================================================== */}
      {/* 7. FREQUENTLY ASKED QUESTIONS                            */}
      {/* ======================================================== */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="border-t border-black/5 dark:border-white/10 pt-16 space-y-8">
          <div className="text-center max-w-2xl mx-auto space-y-2">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
              Common Questions
            </div>
            <h2 className="font-heading text-3xl sm:text-4xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              Frequently Asked Questions
            </h2>
            <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8]">
              Everything you need to know about StandNote 2.0 and our Liquid Glass meeting intelligence platform.
            </p>
          </div>

          <FaqAccordion />
        </div>
      </section>

      {/* ======================================================== */}
      {/* 8. FINAL CTA BANNER                                      */}
      {/* ======================================================== */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pb-10 sm:pb-20">
        <div className="glass-elevated p-6 sm:p-10 md:p-14 text-center space-y-5 sm:space-y-6 rounded-3xl border border-black/5 dark:border-white/10 relative overflow-hidden shadow-2xl">
          <div
            className="absolute -top-12 -right-12 w-64 h-64 rounded-full bg-[#60B1FF]/30 blur-3xl pointer-events-none"
            aria-hidden="true"
          />
          <div
            className="absolute -bottom-12 -left-12 w-64 h-64 rounded-full bg-[#0084FF]/25 blur-3xl pointer-events-none"
            aria-hidden="true"
          />

          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
            Get Started Today
          </div>

          <h2 className="font-heading text-3xl sm:text-4xl lg:text-5xl font-bold tracking-tight max-w-2xl mx-auto text-[#171B2B] dark:text-[#F8FAFC] leading-tight">
            Make your next meeting more meaningful.
          </h2>

          <p className="text-xs sm:text-base text-[#667085] dark:text-[#94A3B8] max-w-xl mx-auto leading-relaxed">
            Capture what matters, understand what was discussed, and leave every meeting with clear next steps.
          </p>

          <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-center gap-3 sm:gap-4 pt-2">
            <NavLink
              to="/register"
              className="glass-btn-primary min-h-[48px] px-6 sm:px-8 py-3.5 text-sm font-semibold flex items-center justify-center gap-2.5 shadow-xl hover:shadow-2xl transition-all"
            >
              <span>Get Started with StandNote</span>
              <div className="w-5 h-5 rounded-full bg-white/20 flex items-center justify-center">
                <ArrowRight className="w-3 h-3 stroke-[2.5]" />
              </div>
            </NavLink>
            <NavLink
              to="/how-it-works"
              className="glass-btn-secondary min-h-[48px] px-6 py-3.5 text-sm font-semibold flex items-center justify-center whitespace-nowrap"
            >
              Explore How It Works
            </NavLink>
          </div>

          <div className="pt-2 text-xs text-[#667085] dark:text-[#94A3B8]">
            Free tier available · No credit card required · Instant setup in 60 seconds
          </div>
        </div>
      </section>
    </div>
  );
};
