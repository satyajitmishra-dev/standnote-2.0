import React, { useEffect, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { Check, ShieldCheck, ArrowRight, Sparkles } from 'lucide-react';
import { useAppSelector } from '../../../app/hooks';
import {
  billingApi,
  BillingCycle,
  formatPaiseInr,
  formatStorageBytes,
  SubscriptionPlanDto,
} from '../../../lib/api/billing-api';

interface PricingSectionProps {
  showHeader?: boolean;
}

const FALLBACK_PLANS: SubscriptionPlanDto[] = [
  {
    code: 'SPARK',
    name: 'Spark',
    tagline: 'Free forever for individual builders and solo researchers.',
    currency: 'INR',
    regularPriceMonthlyPaise: 0,
    priceMonthlyPaise: 0,
    priceYearlyPaise: 0,
    annualPurchaseVisible: false,
    offerEnabled: false,
    discountPercentage: 0,
    maxUploadBytes: 100_000_000,
    storageLimitBytes: 1_000_000_000,
    monthlyTranscriptionMinutes: 60,
    monthlyMeetingLimit: 10,
    maxMeetingDurationMinutes: 60,
    maxWorkspaces: 1,
    maxMembers: 3,
    retentionDays: 7,
    autopaySupported: false,
    priorityProcessing: false,
    advancedAnalytics: false,
  },
  {
    code: 'FLOW',
    name: 'Flow',
    tagline: 'Special Launch Offer for growing product and engineering teams.',
    currency: 'INR',
    regularPriceMonthlyPaise: 49900,
    priceMonthlyPaise: 4900,
    priceYearlyPaise: 499000,
    annualPurchaseVisible: false,
    offerEnabled: true,
    offerLabel: '90% OFF Launch Offer',
    discountPercentage: 90,
    maxUploadBytes: 599_000_000,
    storageLimitBytes: 15_000_000_000,
    monthlyTranscriptionMinutes: 300,
    monthlyMeetingLimit: 50,
    maxMeetingDurationMinutes: 180,
    maxWorkspaces: 3,
    maxMembers: 10,
    retentionDays: 90,
    autopaySupported: true,
    priorityProcessing: false,
    advancedAnalytics: true,
  },
  {
    code: 'SUMMIT',
    name: 'Summit',
    tagline: 'High-capacity AI intelligence and priority processing at scale.',
    currency: 'INR',
    regularPriceMonthlyPaise: 149900,
    priceMonthlyPaise: 149900,
    priceYearlyPaise: 1499000,
    annualPurchaseVisible: true,
    offerEnabled: false,
    discountPercentage: 0,
    maxUploadBytes: 5_000_000_000,
    storageLimitBytes: 100_000_000_000,
    monthlyTranscriptionMinutes: 1200,
    monthlyMeetingLimit: 150,
    maxMeetingDurationMinutes: 480,
    maxWorkspaces: 10,
    maxMembers: 50,
    retentionDays: 365,
    autopaySupported: true,
    priorityProcessing: true,
    advancedAnalytics: true,
  },
];

export const PricingSection: React.FC<PricingSectionProps> = ({ showHeader = true }) => {
  const navigate = useNavigate();
  const isAuthenticated = useAppSelector((s) => s.auth.status === 'AUTHENTICATED');
  const [billingCycle, setBillingCycle] = useState<BillingCycle>('MONTHLY');
  const [plans, setPlans] = useState<SubscriptionPlanDto[]>(FALLBACK_PLANS);

  useEffect(() => {
    billingApi
      .getPlans()
      .then((data) => {
        if (Array.isArray(data) && data.length > 0) {
          setPlans(data);
        }
      })
      .catch(() => {
        // Keep fallback plans if backend is unreachable
      });
  }, []);

  const handleSelectPlan = (plan: SubscriptionPlanDto) => {
    if (plan.code === 'SPARK') {
      navigate(isAuthenticated ? '/app' : '/register');
      return;
    }
    const effectiveCycle: BillingCycle =
      billingCycle === 'YEARLY' && plan.annualPurchaseVisible ? 'YEARLY' : 'MONTHLY';
    if (!isAuthenticated) {
      navigate(`/login`);
      return;
    }
    navigate(`/billing/checkout?plan=${plan.code}&cycle=${effectiveCycle}`);
  };

  const buildFeatures = (plan: SubscriptionPlanDto): string[] => [
    `${formatStorageBytes(plan.storageLimitBytes)} total cloud storage`,
    `Up to ${formatStorageBytes(plan.maxUploadBytes)} single-file upload`,
    `${plan.monthlyTranscriptionMinutes} transcription minutes / month`,
    `${plan.monthlyMeetingLimit} meetings / month (max ${plan.maxMeetingDurationMinutes} min each)`,
    `${plan.maxWorkspaces} owned workspace${plan.maxWorkspaces > 1 ? 's' : ''} · ${plan.maxMembers} members/workspace`,
    `${plan.retentionDays}-day raw audio retention`,
    plan.priorityProcessing ? 'Priority AI background processing' : 'Automated Whisper + Gemini notes',
    plan.autopaySupported ? 'Razorpay UPI AutoPay & recurring billing' : 'Free forever · no card required',
  ];

  return (
    <div className="space-y-10">
      {showHeader && (
        <div className="text-center max-w-2xl mx-auto space-y-3">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-xs font-semibold border border-[#0084FF]/15">
            Transparent India-First Plans (INR)
          </div>
          <h2 className="font-heading text-3xl sm:text-4xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
            Scale your meeting intelligence
          </h2>
          <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed">
            Every plan includes Chrome extension capture, multi-speaker transcription, Gemini summaries,
            action items, and decision extraction.
          </p>
        </div>
      )}

      {/* Monthly / Annual Billing Toggle */}
      <div className="flex items-center justify-center">
        <div className="p-1 rounded-full glass-recessed flex flex-wrap items-center justify-center gap-1 border border-black/5 dark:border-white/10 shadow-xs max-w-full">
          <button
            type="button"
            onClick={() => setBillingCycle('MONTHLY')}
            className={`min-h-[44px] px-4 py-2 rounded-full text-xs font-semibold transition-all cursor-pointer ${
              billingCycle === 'MONTHLY'
                ? 'bg-[#0084FF] text-white shadow-sm'
                : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
            }`}
          >
            Monthly Billing
          </button>
          <button
            type="button"
            onClick={() => setBillingCycle('YEARLY')}
            className={`min-h-[44px] px-4 py-2 rounded-full text-xs font-semibold transition-all flex items-center gap-1.5 cursor-pointer ${
              billingCycle === 'YEARLY'
                ? 'bg-[#0084FF] text-white shadow-sm'
                : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
            }`}
          >
            <span>Annual Billing</span>
            <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#60B1FF]/25 text-[#0084FF] dark:text-[#F8FAFC] dark:bg-white/20">
              2 Months Free
            </span>
          </button>
        </div>
      </div>

      {/* Plans Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-7 items-stretch">
        {plans.map((plan) => {
          const isFlow = plan.code === 'FLOW';
          const showAnnual = billingCycle === 'YEARLY' && plan.annualPurchaseVisible;
          const activePricePaise = showAnnual ? plan.priceYearlyPaise : plan.priceMonthlyPaise;
          const showPromo =
            !showAnnual &&
            plan.offerEnabled &&
            plan.regularPriceMonthlyPaise > plan.priceMonthlyPaise;

          return (
            <div
              key={plan.code}
              className={`p-5 sm:p-7 rounded-2xl flex flex-col justify-between space-y-6 relative transition-all ${
                isFlow
                  ? 'glass-elevated border-2 border-[#0084FF] shadow-xl lg:scale-[1.02]'
                  : 'glass-card-interactive'
              }`}
            >
              {isFlow && (
                <div className="absolute -top-3.5 left-1/2 -translate-x-1/2 px-3.5 py-1 rounded-full bg-[#0084FF] text-white text-[10px] font-bold uppercase tracking-wider shadow-md flex items-center gap-1 whitespace-nowrap">
                  <Sparkles className="w-3 h-3" />
                  <span>{plan.offerLabel || 'Special Launch Offer'}</span>
                </div>
              )}

              <div className="space-y-5">
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold uppercase tracking-wider text-[#0084FF] dark:text-[#60B1FF]">
                      {plan.name}
                    </span>
                    {showPromo && plan.discountPercentage > 0 && (
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-500/15 text-emerald-600 dark:text-emerald-400">
                        {plan.discountPercentage}% OFF
                      </span>
                    )}
                  </div>

                  {/* Price display in INR */}
                  <div className="flex items-baseline gap-2 mt-2">
                    <span className="font-heading text-4xl sm:text-5xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                      {formatPaiseInr(activePricePaise)}
                    </span>
                    {showPromo && (
                      <span className="text-lg line-through text-[#667085] dark:text-[#94A3B8]">
                        {formatPaiseInr(plan.regularPriceMonthlyPaise)}
                      </span>
                    )}
                    <span className="text-xs text-[#667085] dark:text-[#94A3B8]">
                      {activePricePaise === 0 ? 'forever' : showAnnual ? '/ year' : '/ month'}
                    </span>
                  </div>

                  {isFlow && billingCycle === 'YEARLY' && !plan.annualPurchaseVisible && (
                    <p className="text-[11px] font-medium text-[#0084FF] dark:text-[#60B1FF] mt-1">
                      Launch offer ₹49/month applies to monthly billing
                    </p>
                  )}

                  <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-2 leading-relaxed">
                    {plan.tagline}
                  </p>
                </div>

                <ul className="space-y-2.5 pt-2 border-t border-black/5 dark:border-white/10">
                  {buildFeatures(plan).map((feature) => (
                    <li
                      key={feature}
                      className="flex items-start gap-2.5 text-xs text-[#171B2B] dark:text-[#F8FAFC]"
                    >
                      <Check className="w-4 h-4 text-[#0084FF] shrink-0 mt-0.5" />
                      <span>{feature}</span>
                    </li>
                  ))}
                </ul>
              </div>

              <button
                type="button"
                onClick={() => handleSelectPlan(plan)}
                className={`w-full min-h-[44px] py-3 px-4 rounded-xl text-xs font-semibold flex items-center justify-center gap-2 transition-all cursor-pointer ${
                  isFlow || plan.code === 'SUMMIT'
                    ? 'glass-btn-primary'
                    : 'glass-surface text-[#171B2B] dark:text-[#F8FAFC] hover:border-[#0084FF]/40'
                }`}
              >
                <span>
                  {plan.code === 'SPARK'
                    ? isAuthenticated
                      ? 'Go to Dashboard'
                      : 'Start Free on Spark'
                    : `Upgrade to ${plan.name}`}
                </span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          );
        })}
      </div>

      <div className="flex items-center justify-center gap-2 text-xs text-[#667085] dark:text-[#94A3B8]">
        <ShieldCheck className="w-4 h-4 text-[#0084FF]" />
        <span>
          Secured by Razorpay Subscriptions · UPI AutoPay &amp; recurring cards supported · Cancel anytime
        </span>
      </div>
    </div>
  );
};
