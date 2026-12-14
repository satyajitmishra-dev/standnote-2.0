/**
 * StandNote 2.0 Centralized India-First Pricing Configuration
 *
 * All figures are modeled in Indian Rupees (INR ₹) formatted via the standard
 * `Intl.NumberFormat('en-IN')` API with zero guessing or ad-hoc string formatting.
 */

export interface PricingDetails {
  amount: number | null; // null for custom
  display: string;
  period: string;
  savingsNote?: string;
}

export interface PricingPlan {
  id: 'starter' | 'pro' | 'enterprise';
  name: string;
  tagline: string;
  badge?: string;
  isPopular?: boolean;
  pricing: {
    monthly: PricingDetails;
    annual: PricingDetails;
  };
  ctaLabel: string;
  ctaHref: string;
  targetAudience: string;
  features: Array<{
    title: string;
    highlight?: boolean;
  }>;
}

/**
 * Standard Indian Rupee currency formatter following en-IN formatting conventions.
 */
export const formatINR = (amount: number): string => {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(amount);
};

export const PRICING_PLANS: PricingPlan[] = [
  {
    id: 'starter',
    name: 'Starter',
    tagline: 'Forever free for individual builders and solo researchers.',
    badge: 'Free Tier',
    isPopular: false,
    pricing: {
      monthly: {
        amount: 0,
        display: '₹0',
        period: 'forever',
      },
      annual: {
        amount: 0,
        display: '₹0',
        period: 'forever',
      },
    },
    ctaLabel: 'Start Taking Smarter Notes',
    ctaHref: '/register',
    targetAudience: 'Individual engineers, consultants, and students.',
    features: [
      { title: '10 meeting recordings per month' },
      { title: 'Automated multi-speaker diarization' },
      { title: 'Concise executive summaries & key discussion points' },
      { title: 'Interactive audio scrub-to-seek playback' },
      { title: 'Personal action items checklist' },
      { title: '7-day cloud meeting retention' },
    ],
  },
  {
    id: 'pro',
    name: 'Team Pro',
    tagline: 'High-signal meeting intelligence for modern engineering and product squads.',
    badge: 'Most Popular',
    isPopular: true,
    pricing: {
      monthly: {
        amount: 1999,
        display: formatINR(1999),
        period: '/ seat / month',
      },
      annual: {
        amount: 1599,
        display: formatINR(1599),
        period: '/ seat / month, billed annually',
        savingsNote: 'Save 20% with annual billing',
      },
    },
    ctaLabel: 'Start 14-Day Pro Trial',
    ctaHref: '/register',
    targetAudience: 'Engineering teams, managers, and growing startups.',
    features: [
      { title: 'Unlimited meeting recordings & uploads', highlight: true },
      { title: 'Multi-tenant team workspaces with Owner & Member roles', highlight: true },
      { title: 'Structured decisions & action item assignee tracking', highlight: true },
      { title: 'Full-text transcript search across all past team meetings' },
      { title: 'Audio player with variable speed & timestamp navigation' },
      { title: 'Export summaries to Markdown, PDF, and clipboard' },
      { title: 'Priority transcription processing queue' },
      { title: 'Unlimited cloud meeting retention' },
    ],
  },
  {
    id: 'enterprise',
    name: 'Enterprise Sovereign',
    tagline: 'Dedicated compliance, data residency, and SLA guarantees for scaled orgs.',
    badge: 'Sovereign',
    isPopular: false,
    pricing: {
      monthly: {
        amount: null,
        display: 'Custom',
        period: 'tailored to your team size',
      },
      annual: {
        amount: null,
        display: 'Custom',
        period: 'annual contract with dedicated SLA',
        savingsNote: 'Volume discounts available',
      },
    },
    ctaLabel: 'Talk with Our Team',
    ctaHref: 'mailto:sales@standnote.ai?subject=StandNote%20Enterprise%20Inquiry',
    targetAudience: 'Enterprises, security-sensitive orgs, and regulated industries.',
    features: [
      { title: 'Dedicated private instance or self-hosted backend' },
      { title: 'Custom data residency & zero-retention model agreements' },
      { title: 'SAML 2.0 SSO, Okta, and Azure AD integration' },
      { title: 'Granular role-based permissions & comprehensive audit logs' },
      { title: '99.95% uptime SLA with 24/7 dedicated support' },
      { title: 'Custom API integration & engineering onboarding' },
    ],
  },
];

export const PRICING_FAQ = [
  {
    question: 'Can I switch between monthly and annual billing at any time?',
    answer:
      'Yes. You can switch your billing frequency anytime from your workspace settings. When upgrading to annual billing, your remaining monthly balance is automatically prorated as credit toward your annual plan.',
  },
  {
    question: 'Are there any hidden recording upload limits on the Team Pro plan?',
    answer:
      'No. Team Pro includes unlimited meeting audio and video recordings. Each individual recording can be up to 4 hours long, accommodating standard sprints, town halls, and design syncs.',
  },
  {
    question: 'Do you charge for viewers or passive meeting attendees?',
    answer:
      'No. Seats are only assigned to team members who upload recordings, manage workspace settings, or require active transcription privileges. Team members who only read shared notes or view summaries are free.',
  },
  {
    question: 'Do you offer Indian payment methods (UPI, Netbanking, Cards)?',
    answer:
      'Yes. We support all major Indian credit and debit cards, UPI payments, and Netbanking through our certified payment gateway, with full GST invoicing available for Indian businesses.',
  },
];
