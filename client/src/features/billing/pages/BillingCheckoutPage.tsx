import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  ShieldCheck,
  Sparkles,
  Loader2,
  AlertCircle,
  ArrowLeft,
  Check,
  CreditCard,
} from 'lucide-react';
import {
  billingApi,
  BillingCycle,
  formatPaiseInr,
  formatStorageBytes,
  PlanCode,
  SubscriptionPlanDto,
} from '../../../lib/api/billing-api';

declare global {
  interface Window {
    Razorpay?: new (options: Record<string, any>) => {
      open: () => void;
      on: (event: string, handler: (resp: any) => void) => void;
    };
  }
}

function loadRazorpayScript(): Promise<boolean> {
  if (window.Razorpay) return Promise.resolve(true);
  return new Promise((resolve) => {
    const script = document.createElement('script');
    script.src = 'https://checkout.razorpay.com/v1/checkout.js';
    script.async = true;
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });
}

export const BillingCheckoutPage: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const rawPlan = (searchParams.get('plan') || 'FLOW').toUpperCase() as PlanCode;
  const rawCycle = (searchParams.get('cycle') || 'MONTHLY').toUpperCase() as BillingCycle;

  const [plan, setPlan] = useState<SubscriptionPlanDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    billingApi
      .getPlans()
      .then((plans) => {
        const match = plans.find((p) => p.code === rawPlan) || plans.find((p) => p.code === 'FLOW') || null;
        setPlan(match);
      })
      .catch((err) => {
        setError(err?.message || 'Unable to load plan pricing.');
      })
      .finally(() => setLoading(false));
  }, [rawPlan]);

  const effectiveCycle: BillingCycle =
    plan && rawCycle === 'YEARLY' && plan.annualPurchaseVisible ? 'YEARLY' : 'MONTHLY';

  const payablePaise = plan
    ? effectiveCycle === 'YEARLY'
      ? plan.priceYearlyPaise
      : plan.priceMonthlyPaise
    : 0;
  const regularPaise = plan
    ? effectiveCycle === 'YEARLY'
      ? plan.priceYearlyPaise
      : plan.regularPriceMonthlyPaise
    : 0;
  const isPromo = Boolean(
    plan && effectiveCycle === 'MONTHLY' && plan.offerEnabled && regularPaise > payablePaise
  );

  const handleStartCheckout = async () => {
    if (!plan || submitting) return;
    setError(null);
    setSubmitting(true);

    try {
      const sdkLoaded = await loadRazorpayScript();
      if (!sdkLoaded || !window.Razorpay) {
        throw new Error('Unable to load Razorpay Checkout. Please check your internet connection.');
      }

      const checkout = await billingApi.initiateCheckout(plan.code, effectiveCycle);

      const rzp = new window.Razorpay({
        key: checkout.razorpayKeyId,
        subscription_id: checkout.razorpaySubscriptionId,
        name: 'StandNote',
        description: `${checkout.planName} (${checkout.billingCycle})`,
        prefill: {
          name: checkout.customerName,
          email: checkout.customerEmail,
        },
        theme: { color: '#0084FF' },
        modal: {
          ondismiss: () => {
            setSubmitting(false);
          },
        },
        handler: async (response: {
          razorpay_payment_id: string;
          razorpay_subscription_id: string;
          razorpay_signature: string;
        }) => {
          try {
            await billingApi.verifyPayment({
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySubscriptionId: response.razorpay_subscription_id,
              razorpaySignature: response.razorpay_signature,
            });
            navigate(`/billing/success?plan=${checkout.planCode}`, { replace: true });
          } catch (verifyErr: any) {
            if (verifyErr?.statusCode === 402 || verifyErr?.errorCode === 'PAYMENT_PENDING') {
              navigate('/billing/pending', { replace: true });
            } else {
              navigate(
                `/billing/failed?reason=${encodeURIComponent(verifyErr?.message || 'Verification failed')}`,
                { replace: true }
              );
            }
          }
        },
      });

      rzp.on('payment.failed', (resp: any) => {
        const msg = resp?.error?.description || 'Payment authorization failed.';
        navigate(`/billing/failed?reason=${encodeURIComponent(msg)}`, { replace: true });
      });

      rzp.open();
    } catch (err: any) {
      setError(err?.message || 'Unable to start checkout.');
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="max-w-2xl mx-auto p-6 sm:p-10 flex items-center justify-center">
        <Loader2 className="w-6 h-6 animate-spin text-[#0084FF]" />
      </div>
    );
  }

  return (
    <div className="max-w-2xl mx-auto p-4 sm:p-8 space-y-6">
      <button
        type="button"
        onClick={() => navigate('/billing/plans')}
        className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#667085] hover:text-[#0084FF] cursor-pointer"
      >
        <ArrowLeft className="w-3.5 h-3.5" />
        <span>Back to Plans</span>
      </button>

      {plan && (
        <div className="glass-elevated p-5 sm:p-8 rounded-2xl space-y-6">
          <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-4">
            <div className="min-w-0">
              {isPromo && (
                <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-[#0084FF]/12 text-[#0084FF] text-[10px] font-bold uppercase tracking-wider mb-2">
                  <Sparkles className="w-3 h-3" />
                  <span>{plan.offerLabel || 'Special Launch Offer'}</span>
                </span>
              )}
              <h1 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Subscribe to {plan.name}
              </h1>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-1">{plan.tagline}</p>
            </div>
            <div className="sm:text-right shrink-0">
              <div className="flex items-baseline sm:justify-end gap-2">
                <span className="font-heading text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                  {formatPaiseInr(payablePaise)}
                </span>
                {isPromo && (
                  <span className="text-sm line-through text-[#667085]">
                    {formatPaiseInr(regularPaise)}
                  </span>
                )}
              </div>
              <span className="text-[11px] text-[#667085]">
                per {effectiveCycle === 'YEARLY' ? 'year' : 'month'}
              </span>
            </div>
          </div>

          <div className="glass-recessed rounded-xl p-4 space-y-2 text-xs">
            <div className="flex items-center gap-2 font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
              <Check className="w-4 h-4 text-[#0084FF]" />
              <span>{formatStorageBytes(plan.storageLimitBytes)} cloud storage · {formatStorageBytes(plan.maxUploadBytes)} max file upload</span>
            </div>
            <div className="flex items-center gap-2 font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
              <Check className="w-4 h-4 text-[#0084FF]" />
              <span>{plan.monthlyTranscriptionMinutes} transcription minutes/month · {plan.monthlyMeetingLimit} meetings/month</span>
            </div>
            <div className="flex items-center gap-2 font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
              <Check className="w-4 h-4 text-[#0084FF]" />
              <span>{plan.retentionDays}-day raw audio retention · up to {plan.maxWorkspaces} workspaces</span>
            </div>
          </div>

          <div className="rounded-xl border border-[#0084FF]/20 bg-[#0084FF]/5 p-4 text-xs space-y-1.5">
            <div className="flex items-center gap-2 font-bold text-[#0084FF]">
              <CreditCard className="w-4 h-4" />
              <span>AutoPay &amp; Billing Authorization</span>
            </div>
            <p className="text-[#667085] dark:text-[#94A3B8] leading-relaxed">
              Total due today: <strong>{formatPaiseInr(payablePaise)}</strong>. By completing checkout,
              you authorize recurring AutoPay via Razorpay (UPI AutoPay or supported recurring cards) for{' '}
              <strong>
                {formatPaiseInr(payablePaise)}/{effectiveCycle === 'YEARLY' ? 'year' : 'month'}
              </strong>
              . You can cancel AutoPay anytime from Billing Settings and retain access until the end of your paid period.
            </p>
          </div>

          {error && (
            <div className="p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-600 dark:text-rose-400 text-xs flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <button
            type="button"
            onClick={handleStartCheckout}
            disabled={submitting}
            className="glass-btn-primary w-full min-h-[48px] py-3.5 text-xs font-bold rounded-xl flex items-center justify-center gap-2 cursor-pointer disabled:opacity-60"
          >
            {submitting ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" />
                <span>Opening Razorpay Checkout...</span>
              </>
            ) : (
              <>
                <ShieldCheck className="w-4 h-4" />
                <span>Authorize &amp; Pay {formatPaiseInr(payablePaise)}</span>
              </>
            )}
          </button>
        </div>
      )}
    </div>
  );
};
