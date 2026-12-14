import React, { useState } from 'react';
import { NavLink } from 'react-router-dom';
import { Check, ShieldCheck, ArrowRight } from 'lucide-react';
import { PRICING_PLANS } from '../data/pricingData';

interface PricingSectionProps {
  showHeader?: boolean;
}

export const PricingSection: React.FC<PricingSectionProps> = ({ showHeader = true }) => {
  const [billingCycle, setBillingCycle] = useState<'monthly' | 'annual'>('annual');

  return (
    <div className="space-y-12">
      {showHeader && (
        <div className="text-center max-w-2xl mx-auto space-y-3">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
            Transparent India-First Plans
          </div>
          <h2 className="font-heading text-3xl sm:text-4xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
            Predictable plans for growing teams
          </h2>
          <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
            All tiers include multi-speaker transcription, automated executive summaries, and action item tracking.
            No hidden conversion charges.
          </p>
        </div>
      )}

      {/* Monthly / Annual Billing Toggle */}
      <div className="flex items-center justify-center">
        <div className="p-1.5 rounded-full glass-recessed flex items-center gap-1 border border-black/5 dark:border-white/10 shadow-xs">
          <button
            onClick={() => setBillingCycle('monthly')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${
              billingCycle === 'monthly'
                ? 'bg-[#0084FF] text-white shadow-sm'
                : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
            }`}
          >
            Monthly Billing
          </button>
          <button
            onClick={() => setBillingCycle('annual')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all flex items-center gap-1.5 ${
              billingCycle === 'annual'
                ? 'bg-[#0084FF] text-white shadow-sm'
                : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
            }`}
          >
            <span>Annual Billing</span>
            <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#60B1FF]/25 text-[#0084FF] dark:text-[#F8FAFC] dark:bg-white/20">
              Save 20%
            </span>
          </button>
        </div>
      </div>

      {/* Plans Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8 items-stretch">
        {PRICING_PLANS.map((plan) => {
          const pricingInfo = plan.pricing[billingCycle];
          const isPro = plan.isPopular;

          return (
            <div
              key={plan.id}
              className={`p-7 rounded-2xl flex flex-col justify-between space-y-6 relative transition-all ${
                isPro
                  ? 'glass-elevated border-2 border-[#0084FF] shadow-xl scale-[1.02]'
                  : 'glass-card-interactive'
              }`}
            >
              {isPro && (
                <div className="absolute -top-3.5 left-1/2 -translate-x-1/2 px-3.5 py-1 rounded-full bg-[#0084FF] text-white text-[10px] font-bold uppercase tracking-wider shadow-md">
                  {plan.badge}
                </div>
              )}

              <div className="space-y-5">
                <div>
                  <div className="text-xs font-bold uppercase tracking-wider text-[#0084FF] dark:text-[#60B1FF]">
                    {plan.name}
                  </div>

                  {/* Price display in INR */}
                  <div className="flex items-baseline gap-1.5 mt-2">
                    <span className="font-heading text-4xl sm:text-5xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                      {pricingInfo.display}
                    </span>
                    <span className="text-xs text-[#667085] dark:text-[#94A3B8]">
                      {pricingInfo.period}
                    </span>
                  </div>

                  {pricingInfo.savingsNote && (
                    <div className="text-[11px] font-semibold text-[#16A34A] dark:text-[#22C55E] mt-1">
                      {pricingInfo.savingsNote}
                    </div>
                  )}

                  <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-2 leading-relaxed">
                    {plan.tagline}
                  </p>
                </div>

                {/* Features List */}
                <div className="space-y-2 pt-2 border-t border-black/5 dark:border-white/10">
                  <span className="text-[11px] font-bold uppercase tracking-wider text-[#667085] dark:text-[#94A3B8]">
                    Included Benefits
                  </span>
                  <ul className="space-y-2.5 text-xs text-[#171B2B] dark:text-[#F8FAFC]">
                    {plan.features.slice(0, 5).map((feature, fIdx) => (
                      <li key={fIdx} className="flex items-start gap-2.5">
                        <Check className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF] shrink-0 mt-0.5" />
                        <span className={feature.highlight ? 'font-semibold' : ''}>
                          {feature.title}
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>

              {/* Call to Action */}
              <div className="pt-4 border-t border-black/5 dark:border-white/10 space-y-2">
                {plan.ctaHref.startsWith('mailto:') ? (
                  <a
                    href={plan.ctaHref}
                    className="glass-btn-secondary w-full py-2.5 px-4 text-xs font-semibold text-center block"
                  >
                    {plan.ctaLabel}
                  </a>
                ) : (
                  <NavLink
                    to={plan.ctaHref}
                    className={`w-full py-2.5 px-4 text-xs font-semibold text-center block ${
                      isPro ? 'glass-btn-primary' : 'glass-btn-secondary'
                    }`}
                  >
                    {plan.ctaLabel}
                  </NavLink>
                )}
                <div className="text-[11px] text-center text-[#667085] dark:text-[#94A3B8]">
                  {plan.targetAudience}
                </div>
              </div>
            </div>
          );
        })}
      </div>

      {/* Bottom Trust & Capability Note */}
      <div className="flex flex-col sm:flex-row items-center justify-center gap-6 text-xs text-[#667085] dark:text-[#94A3B8] text-center pt-2">
        <span className="flex items-center gap-1.5">
          <ShieldCheck className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          <span>GST-compliant invoicing available for Indian companies</span>
        </span>
        <span aria-hidden="true" className="hidden sm:inline text-black/10 dark:text-white/20">·</span>
        <span>Supports UPI, Cards & Netbanking</span>
        <span aria-hidden="true" className="hidden sm:inline text-black/10 dark:text-white/20">·</span>
        <span>14-day money-back guarantee on Team Pro</span>
      </div>
    </div>
  );
};
