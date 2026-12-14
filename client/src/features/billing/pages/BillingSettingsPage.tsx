import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  HardDrive,
  Sparkles,
  AlertTriangle,
  CheckCircle2,
  Loader2,
  CreditCard,
  ArrowUpRight,
  XCircle,
} from 'lucide-react';
import {
  billingApi,
  BillingPaymentDto,
  formatPaiseInr,
  formatStorageBytes,
  StorageUsageResponse,
} from '../../../lib/api/billing-api';

export const BillingSettingsPage: React.FC = () => {
  const navigate = useNavigate();
  const [usage, setUsage] = useState<StorageUsageResponse | null>(null);
  const [payments, setPayments] = useState<BillingPaymentDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [cancelling, setCancelling] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [usageData, paymentPage] = await Promise.all([
        billingApi.getCurrentUsage(),
        billingApi.getPayments(0, 20),
      ]);
      setUsage(usageData);
      setPayments(paymentPage.content || []);
    } catch (err: any) {
      setError(err?.message || 'Unable to load billing and storage details.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleCancelAutoPay = async () => {
    if (!usage || cancelling) return;
    const confirmed = window.confirm(
      `Cancel AutoPay for ${usage.planName}? Your plan remains active until ${new Date(
        usage.subscription.currentPeriodEnd
      ).toLocaleDateString()}.`
    );
    if (!confirmed) return;

    setCancelling(true);
    setError(null);
    try {
      const updated = await billingApi.cancelAutoPay();
      setUsage(updated);
      setNotice('AutoPay has been scheduled for cancellation at the end of your current billing period.');
    } catch (err: any) {
      setError(err?.message || 'Unable to cancel AutoPay.');
    } finally {
      setCancelling(false);
    }
  };

  if (loading) {
    return (
      <div className="max-w-5xl mx-auto p-6 sm:p-10 flex items-center justify-center">
        <Loader2 className="w-6 h-6 animate-spin text-[#0084FF]" />
      </div>
    );
  }

  const isPaid = usage && usage.plan !== 'SPARK';

  return (
    <div className="max-w-5xl mx-auto p-4 sm:p-8 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            Billing &amp; Storage Usage
          </h1>
          <p className="text-xs text-[#667085] dark:text-[#94A3B8] mt-1">
            Manage your subscription plan, cloud audio storage, monthly quotas, and Razorpay AutoPay.
          </p>
        </div>
        <button
          type="button"
          onClick={() => navigate('/billing/plans')}
          className="glass-btn-primary min-h-[44px] px-4 py-2.5 text-xs font-semibold inline-flex items-center justify-center gap-1.5 rounded-xl cursor-pointer self-start sm:self-auto"
        >
          <Sparkles className="w-3.5 h-3.5" />
          <span>{usage?.plan === 'SUMMIT' ? 'View Plans' : 'Upgrade Plan'}</span>
          <ArrowUpRight className="w-3.5 h-3.5" />
        </button>
      </div>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-600 dark:text-rose-400 text-xs">
          {error}
        </div>
      )}
      {notice && (
        <div className="p-3.5 rounded-xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-600 dark:text-emerald-400 text-xs flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{notice}</span>
        </div>
      )}

      {usage && (
        <>
          {usage.warningLevel !== 'NONE' && usage.warningMessage && (
            <div
              className={`p-4 rounded-xl border text-xs flex items-start gap-2.5 ${
                usage.warningLevel === 'BLOCKED_100'
                  ? 'bg-rose-500/10 border-rose-500/25 text-rose-600 dark:text-rose-400'
                  : 'bg-amber-500/10 border-amber-500/25 text-amber-700 dark:text-amber-300'
              }`}
            >
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
              <div className="flex-1">
                <p className="font-semibold">{usage.warningMessage}</p>
              </div>
            </div>
          )}

          {/* Plan & Storage Overview */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <div className="lg:col-span-2 glass-elevated p-6 rounded-2xl space-y-5">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <div className="w-9 h-9 rounded-xl bg-[#0084FF]/15 text-[#0084FF] flex items-center justify-center">
                    <HardDrive className="w-4.5 h-4.5" />
                  </div>
                  <div>
                    <h2 className="text-sm font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                      Cloud Audio Storage
                    </h2>
                    <p className="text-[11px] text-[#667085] dark:text-[#94A3B8]">
                      Max single upload: {formatStorageBytes(usage.storage.maxUploadBytes)} ·{' '}
                      {usage.storage.retentionDays}-day retention
                    </p>
                  </div>
                </div>
                <span className="font-mono text-xs font-bold text-[#0084FF]">
                  {usage.storage.usagePercentage}% used
                </span>
              </div>

              <div className="glass-recessed h-3 w-full rounded-full overflow-hidden p-0.5">
                <div
                  className={`h-full rounded-full transition-all ${
                    usage.storage.usagePercentage >= 90
                      ? 'bg-rose-500'
                      : usage.storage.usagePercentage >= 80
                      ? 'bg-amber-500'
                      : 'bg-[#0084FF]'
                  }`}
                  style={{ width: `${Math.min(100, usage.storage.usagePercentage)}%` }}
                />
              </div>

              <div className="grid grid-cols-3 gap-3 text-xs">
                <div className="glass-recessed p-3 rounded-xl">
                  <span className="text-[11px] text-[#667085]">Used</span>
                  <p className="font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-0.5">
                    {formatStorageBytes(usage.storage.usedBytes)}
                  </p>
                </div>
                <div className="glass-recessed p-3 rounded-xl">
                  <span className="text-[11px] text-[#667085]">Reserved</span>
                  <p className="font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-0.5">
                    {formatStorageBytes(usage.storage.reservedBytes)}
                  </p>
                </div>
                <div className="glass-recessed p-3 rounded-xl">
                  <span className="text-[11px] text-[#667085]">Available</span>
                  <p className="font-bold text-emerald-600 dark:text-emerald-400 mt-0.5">
                    {formatStorageBytes(usage.storage.availableBytes)}
                  </p>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-2 border-t border-black/5 dark:border-white/10 text-xs">
                <div>
                  <span className="text-[#667085]">Transcription Minutes</span>
                  <p className="font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-0.5">
                    {usage.transcription.usedMinutes} / {usage.transcription.monthlyLimitMinutes} min
                  </p>
                </div>
                <div>
                  <span className="text-[#667085]">Monthly Meetings</span>
                  <p className="font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-0.5">
                    {usage.meetings.used} / {usage.meetings.monthlyLimit}
                  </p>
                </div>
                <div>
                  <span className="text-[#667085]">Owned Workspaces</span>
                  <p className="font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-0.5">
                    {usage.workspaces.ownedWorkspaces} / {usage.workspaces.maxWorkspaces}
                  </p>
                </div>
              </div>
            </div>

            {/* Active Subscription Card */}
            <div className="glass-elevated p-6 rounded-2xl flex flex-col justify-between space-y-4">
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold uppercase tracking-wider text-[#0084FF]">
                    Current Plan
                  </span>
                  <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0084FF]/15 text-[#0084FF]">
                    {usage.subscription.status}
                  </span>
                </div>

                <h3 className="font-heading text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                  {usage.planName}
                </h3>

                <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
                  {formatPaiseInr(usage.subscription.agreedAmountPaise)} /{' '}
                  {usage.subscription.billingCycle === 'YEARLY' ? 'year' : 'month'}
                  {usage.subscription.promotional ? ' (Launch Offer locked)' : ''}
                </p>

                <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] space-y-1 pt-2 border-t border-black/5 dark:border-white/10">
                  <p>
                    Period ends:{' '}
                    <strong className="text-[#171B2B] dark:text-[#F8FAFC]">
                      {new Date(usage.subscription.currentPeriodEnd).toLocaleDateString()}
                    </strong>
                  </p>
                  <p>
                    AutoPay:{' '}
                    <strong className="text-[#171B2B] dark:text-[#F8FAFC]">
                      {usage.subscription.autopayEnabled
                        ? 'Enabled'
                        : usage.subscription.cancelAtPeriodEnd
                        ? 'Cancelling at period end'
                        : 'Inactive'}
                    </strong>
                  </p>
                </div>
              </div>

              {isPaid && !usage.subscription.cancelAtPeriodEnd && (
                <button
                  type="button"
                  onClick={handleCancelAutoPay}
                  disabled={cancelling}
                  className="w-full min-h-[44px] py-2.5 px-3 rounded-xl border border-rose-500/30 text-rose-600 dark:text-rose-400 text-xs font-semibold hover:bg-rose-500/10 flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-50"
                >
                  <XCircle className="w-3.5 h-3.5" />
                  <span>{cancelling ? 'Cancelling...' : 'Cancel AutoPay'}</span>
                </button>
              )}
            </div>
          </div>

          {/* Payment History */}
          <div className="glass-elevated p-6 rounded-2xl space-y-4">
            <div className="flex items-center gap-2">
              <CreditCard className="w-4 h-4 text-[#0084FF]" />
              <h2 className="text-sm font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Payment &amp; Renewal History
              </h2>
            </div>

            {payments.length === 0 ? (
              <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
                No billing transactions recorded yet.
              </p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-b border-black/5 dark:border-white/10 text-[#667085]">
                      <th className="py-2 pr-4 font-semibold">Date</th>
                      <th className="py-2 pr-4 font-semibold">Plan</th>
                      <th className="py-2 pr-4 font-semibold">Amount</th>
                      <th className="py-2 pr-4 font-semibold">Status</th>
                      <th className="py-2 font-semibold">Reference</th>
                    </tr>
                  </thead>
                  <tbody>
                    {payments.map((p) => (
                      <tr
                        key={p.id}
                        className="border-b border-black/5 dark:border-white/5 last:border-0"
                      >
                        <td className="py-2.5 pr-4">
                          {new Date(p.paidAt || p.createdAt).toLocaleDateString()}
                        </td>
                        <td className="py-2.5 pr-4 font-semibold">
                          {p.planCode} ({p.billingCycle})
                        </td>
                        <td className="py-2.5 pr-4 font-mono">
                          {formatPaiseInr(p.amountPaise)}
                        </td>
                        <td className="py-2.5 pr-4">
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                              p.status === 'CAPTURED' || p.status === 'AUTHORIZED'
                                ? 'bg-emerald-500/15 text-emerald-600'
                                : p.status === 'FAILED'
                                ? 'bg-rose-500/15 text-rose-600'
                                : 'bg-amber-500/15 text-amber-600'
                            }`}
                          >
                            {p.status}
                          </span>
                        </td>
                        <td className="py-2.5 font-mono text-[11px] text-[#667085]">
                          {p.providerPaymentId || '—'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
};
