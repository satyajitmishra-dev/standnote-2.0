import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import { PageResponse } from '../../types/api';

export type PlanCode = 'SPARK' | 'FLOW' | 'SUMMIT';
export type BillingCycle = 'MONTHLY' | 'YEARLY';

export interface SubscriptionPlanDto {
  code: PlanCode;
  name: string;
  tagline: string;
  currency: string;
  regularPriceMonthlyPaise: number;
  priceMonthlyPaise: number;
  priceYearlyPaise: number;
  annualPurchaseVisible: boolean;
  offerEnabled: boolean;
  offerLabel?: string | null;
  offerExpiresAt?: string | null;
  discountPercentage: number;
  maxUploadBytes: number;
  storageLimitBytes: number;
  monthlyTranscriptionMinutes: number;
  monthlyMeetingLimit: number;
  maxMeetingDurationMinutes: number;
  maxWorkspaces: number;
  maxMembers: number;
  retentionDays: number;
  autopaySupported: boolean;
  priorityProcessing: boolean;
  advancedAnalytics: boolean;
}

export interface StorageUsageResponse {
  plan: PlanCode;
  planName: string;
  overQuota: boolean;
  warningLevel: 'NONE' | 'WARNING_80' | 'STRONG_90' | 'BLOCKED_100';
  warningMessage?: string | null;
  storage: {
    limitBytes: number;
    usedBytes: number;
    reservedBytes: number;
    availableBytes: number;
    usagePercentage: number;
    maxUploadBytes: number;
    retentionDays: number;
  };
  transcription: {
    monthlyLimitMinutes: number;
    usedSeconds: number;
    reservedSeconds: number;
    usedMinutes: number;
    remainingMinutes: number;
  };
  meetings: {
    monthlyLimit: number;
    used: number;
    remaining: number;
    maxDurationMinutes: number;
  };
  workspaces: {
    maxWorkspaces: number;
    ownedWorkspaces: number;
    maxMembersPerWorkspace: number;
  };
  subscription: {
    id: string;
    status: string;
    billingCycle: BillingCycle;
    currency: string;
    agreedAmountPaise: number;
    regularAmountPaise: number;
    promotional: boolean;
    autopayEnabled: boolean;
    cancelAtPeriodEnd: boolean;
    currentPeriodStart: string;
    currentPeriodEnd: string;
    nextBillingAt?: string | null;
  };
}

export interface CheckoutResponse {
  localSubscriptionId: string;
  provider: string;
  razorpayKeyId: string;
  razorpaySubscriptionId: string;
  planCode: PlanCode;
  planName: string;
  billingCycle: BillingCycle;
  amountPaise: number;
  regularAmountPaise: number;
  currency: string;
  promotional: boolean;
  offerLabel?: string | null;
  customerName: string;
  customerEmail: string;
  authorizationSummary: string;
}

export interface BillingPaymentDto {
  id: string;
  subscriptionId: string;
  planCode: PlanCode;
  billingCycle: BillingCycle;
  amountPaise: number;
  currency: string;
  status: string;
  provider: string;
  providerPaymentId?: string | null;
  providerInvoiceId?: string | null;
  paymentMethod?: string | null;
  failureReason?: string | null;
  paidAt?: string | null;
  createdAt: string;
}

export const formatPaiseInr = (paise: number): string => {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Math.round(paise / 100));
};

export const formatStorageBytes = (bytes: number): string => {
  if (bytes >= 1_000_000_000) {
    return `${(bytes / 1_000_000_000).toFixed(bytes % 1_000_000_000 === 0 ? 0 : 2)} GB`;
  }
  if (bytes >= 1_000_000) {
    return `${(bytes / 1_000_000).toFixed(bytes % 1_000_000 === 0 ? 0 : 1)} MB`;
  }
  if (bytes >= 1_000) {
    return `${(bytes / 1_000).toFixed(1)} KB`;
  }
  return `${bytes} B`;
};

export const billingApi = {
  async getPlans(): Promise<SubscriptionPlanDto[]> {
    const res = await axiosInstance.get<SubscriptionPlanDto[]>(ENDPOINTS.SUBSCRIPTIONS.PLANS);
    return res.data;
  },

  async getCurrentUsage(): Promise<StorageUsageResponse> {
    const res = await axiosInstance.get<StorageUsageResponse>(ENDPOINTS.SUBSCRIPTIONS.CURRENT);
    return res.data;
  },

  async initiateCheckout(planCode: PlanCode, billingCycle: BillingCycle): Promise<CheckoutResponse> {
    const res = await axiosInstance.post<CheckoutResponse>(ENDPOINTS.SUBSCRIPTIONS.CHECKOUT, {
      planCode,
      billingCycle,
    });
    return res.data;
  },

  async verifyPayment(payload: {
    razorpayPaymentId: string;
    razorpaySubscriptionId: string;
    razorpaySignature: string;
  }): Promise<StorageUsageResponse> {
    const res = await axiosInstance.post<StorageUsageResponse>(
      ENDPOINTS.SUBSCRIPTIONS.VERIFY_PAYMENT,
      payload
    );
    return res.data;
  },

  async cancelAutoPay(): Promise<StorageUsageResponse> {
    const res = await axiosInstance.post<StorageUsageResponse>(ENDPOINTS.SUBSCRIPTIONS.CANCEL);
    return res.data;
  },

  async getPayments(page = 0, size = 20): Promise<PageResponse<BillingPaymentDto>> {
    const res = await axiosInstance.get<PageResponse<BillingPaymentDto>>(ENDPOINTS.BILLING.PAYMENTS, {
      params: { page, size },
    });
    return res.data;
  },
};
