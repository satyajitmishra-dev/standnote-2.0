import React from 'react';
import { PricingSection } from '../components/PricingSection';
import { FaqAccordion } from '../components/FaqAccordion';
import { ArrowRight, ShieldCheck } from 'lucide-react';

export const PricingPage: React.FC = () => {
  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-20 space-y-20">
      {/* Centralized India-First Pricing Grid */}
      <PricingSection showHeader={true} />

      {/* Frequently Asked Questions */}
      <div className="pt-12 border-t border-black/5 dark:border-white/10 space-y-8">
        <div className="text-center max-w-2xl mx-auto space-y-2">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
            Billing & Architecture Questions
          </div>
          <h2 className="font-heading text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            Frequently Asked Questions
          </h2>
          <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8]">
            Everything you need to know about plans, security, and workspace entitlements.
          </p>
        </div>

        <FaqAccordion />
      </div>

      {/* Enterprise Contact Box in Liquid Glass */}
      <div className="glass-elevated p-8 sm:p-10 rounded-2xl max-w-4xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-6 shadow-xl">
        <div className="space-y-2 text-center sm:text-left">
          <div className="flex items-center justify-center sm:justify-start gap-2 text-xs font-bold uppercase tracking-wider text-[#0084FF] dark:text-[#60B1FF]">
            <ShieldCheck className="w-4 h-4" />
            <span>Need Custom Enterprise Terms?</span>
          </div>
          <h3 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            Custom agreements, SLAs, & dedicated data residency
          </h3>
          <p className="text-xs text-[#667085] dark:text-[#94A3B8] max-w-lg">
            We work with security teams, financial institutions, and regulated enterprises requiring
            dedicated data residency in India and custom MSA agreements.
          </p>
        </div>

        <a
          href="mailto:sales@standnote.ai?subject=StandNote%20Enterprise%20Sovereign%20Inquiry"
          className="glass-btn-primary px-6 py-3.5 text-xs whitespace-nowrap shrink-0 flex items-center gap-2"
        >
          <span>Contact Sales</span>
          <ArrowRight className="w-3.5 h-3.5 stroke-[2.5]" />
        </a>
      </div>
    </div>
  );
};
