import React from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle2, Clock, AlertCircle } from 'lucide-react';

interface BillingStatusPageProps {
  mode: 'success' | 'pending' | 'failed';
}

export const BillingStatusPage: React.FC<BillingStatusPageProps> = ({ mode }) => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const plan = searchParams.get('plan');
  const reason = searchParams.get('reason');

  return (
    <div className="max-w-lg mx-auto p-6 sm:p-12">
      <div className="glass-elevated p-8 rounded-2xl text-center space-y-4">
        {mode === 'success' && (
          <>
            <CheckCircle2 className="w-12 h-12 text-emerald-500 mx-auto" />
            <h1 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              Subscription Activated
            </h1>
            <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
              Your {plan || 'paid'} plan and AutoPay mandate are active. Your increased storage and
              transcription limits are ready to use immediately.
            </p>
          </>
        )}

        {mode === 'pending' && (
          <>
            <Clock className="w-12 h-12 text-amber-500 mx-auto" />
            <h1 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              Payment Confirmation Pending
            </h1>
            <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
              Razorpay is confirming your AutoPay authorization. Your plan will activate automatically
              once the bank confirms the mandate.
            </p>
          </>
        )}

        {mode === 'failed' && (
          <>
            <AlertCircle className="w-12 h-12 text-rose-500 mx-auto" />
            <h1 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              Payment Not Completed
            </h1>
            <p className="text-xs text-rose-600 dark:text-rose-400">
              {reason || 'Your payment could not be verified. No paid subscription was activated.'}
            </p>
          </>
        )}

        <div className="pt-3 flex gap-3 justify-center">
          <button
            type="button"
            onClick={() => navigate('/settings/billing')}
            className="glass-btn-primary px-5 py-2.5 text-xs font-semibold rounded-xl cursor-pointer"
          >
            Go to Billing &amp; Storage
          </button>
          <button
            type="button"
            onClick={() => navigate('/app')}
            className="glass-surface px-5 py-2.5 text-xs font-semibold rounded-xl cursor-pointer"
          >
            Dashboard
          </button>
        </div>
      </div>
    </div>
  );
};
