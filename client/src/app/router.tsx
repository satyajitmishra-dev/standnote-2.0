import React, { Suspense, lazy } from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';
import { PublicLayout } from '../components/layout/PublicLayout';
import { LandingPage } from '../features/marketing/pages/LandingPage';
import { ProtectedRoute } from '../features/auth/ProtectedRoute';

const FeaturesPage = lazy(() =>
  import('../features/marketing/pages/FeaturesPage').then((m) => ({ default: m.FeaturesPage }))
);
const HowItWorksPage = lazy(() =>
  import('../features/marketing/pages/HowItWorksPage').then((m) => ({ default: m.HowItWorksPage }))
);
const PricingPage = lazy(() =>
  import('../features/marketing/pages/PricingPage').then((m) => ({ default: m.PricingPage }))
);
const LoginPage = lazy(() =>
  import('../features/auth/pages/LoginPage').then((m) => ({ default: m.LoginPage }))
);
const RegisterPage = lazy(() =>
  import('../features/auth/pages/RegisterPage').then((m) => ({ default: m.RegisterPage }))
);
const VerifyEmailPage = lazy(() =>
  import('../features/auth/pages/VerifyEmailPage').then((m) => ({ default: m.VerifyEmailPage }))
);
const AcceptInvitationPage = lazy(() =>
  import('../features/auth/pages/AcceptInvitationPage').then((m) => ({
    default: m.AcceptInvitationPage,
  }))
);
const DashboardLayout = lazy(() =>
  import('../components/layout/DashboardLayout').then((m) => ({ default: m.DashboardLayout }))
);
const RoleDashboardRouter = lazy(() =>
  import('../features/dashboard/pages/RoleDashboardRouter').then((m) => ({
    default: m.RoleDashboardRouter,
  }))
);
const MeetingsPage = lazy(() =>
  import('../features/meetings/pages/MeetingsPage').then((m) => ({ default: m.MeetingsPage }))
);
const MeetingDetailPage = lazy(() =>
  import('../features/meetings/pages/MeetingDetailPage').then((m) => ({
    default: m.MeetingDetailPage,
  }))
);
const ActionItemsPage = lazy(() =>
  import('../features/action-items/pages/ActionItemsPage').then((m) => ({
    default: m.ActionItemsPage,
  }))
);
const InsightsPage = lazy(() =>
  import('../features/insights/pages/InsightsPage').then((m) => ({ default: m.InsightsPage }))
);
const SettingsPage = lazy(() =>
  import('../features/settings/pages/SettingsPage').then((m) => ({ default: m.SettingsPage }))
);
const OrganizationPage = lazy(() =>
  import('../features/organization/pages/OrganizationPage').then((m) => ({
    default: m.OrganizationPage,
  }))
);
const OperationsPage = lazy(() =>
  import('../features/management/pages/OperationsPage').then((m) => ({ default: m.OperationsPage }))
);
const NotFoundPage = lazy(() =>
  import('../features/auth/pages/NotFoundPage').then((m) => ({ default: m.NotFoundPage }))
);
const BillingCheckoutPage = lazy(() =>
  import('../features/billing/pages/BillingCheckoutPage').then((m) => ({
    default: m.BillingCheckoutPage,
  }))
);
const BillingSettingsPage = lazy(() =>
  import('../features/billing/pages/BillingSettingsPage').then((m) => ({
    default: m.BillingSettingsPage,
  }))
);
const BillingStatusPage = lazy(() =>
  import('../features/billing/pages/BillingStatusPage').then((m) => ({
    default: m.BillingStatusPage,
  }))
);

const RouteFallback: React.FC = () => (
  <div className="min-h-[45vh] flex items-center justify-center p-6">
    <div className="glass-surface px-5 py-3 rounded-2xl flex items-center gap-3 text-xs font-medium text-[#667085] dark:text-[#94A3B8]">
      <span className="w-2 h-2 rounded-full bg-[#0084FF] animate-pulse" />
      <span>Loading view...</span>
    </div>
  </div>
);

const withSuspense = (node: React.ReactNode) => (
  <Suspense fallback={<RouteFallback />}>{node}</Suspense>
);

export const router = createBrowserRouter([
  // Public Marketing Website
  {
    path: '/',
    element: <PublicLayout />,
    children: [
      {
        index: true,
        element: <LandingPage />,
      },
      {
        path: 'features',
        element: withSuspense(<FeaturesPage />),
      },
      {
        path: 'how-it-works',
        element: withSuspense(<HowItWorksPage />),
      },
      {
        path: 'pricing',
        element: withSuspense(<PricingPage />),
      },
    ],
  },

  // Public Authentication Pages
  {
    path: '/login',
    element: withSuspense(<LoginPage />),
  },
  {
    path: '/register',
    element: withSuspense(<RegisterPage />),
  },
  {
    path: '/verify-email',
    element: withSuspense(<VerifyEmailPage />),
  },
  {
    path: '/invitations/accept',
    element: withSuspense(<AcceptInvitationPage />),
  },

  // Top-level Application Route Redirects & Aliases
  {
    path: '/dashboard',
    element: <Navigate to="/app" replace />,
  },
  {
    path: '/meetings',
    element: <Navigate to="/app/meetings" replace />,
  },
  {
    path: '/meetings/:id',
    element: <Navigate to="/app/meetings" replace />,
  },
  {
    path: '/action-items',
    element: <Navigate to="/app/action-items" replace />,
  },
  {
    path: '/insights',
    element: <Navigate to="/app/insights" replace />,
  },
  {
    path: '/billing/plans',
    element: <PublicLayout />,
    children: [{ index: true, element: withSuspense(<PricingPage />) }],
  },
  {
    path: '/billing/checkout',
    element: (
      <ProtectedRoute>
        {withSuspense(<DashboardLayout />)}
      </ProtectedRoute>
    ),
    children: [{ index: true, element: withSuspense(<BillingCheckoutPage />) }],
  },
  {
    path: '/billing/success',
    element: (
      <ProtectedRoute>
        {withSuspense(<DashboardLayout />)}
      </ProtectedRoute>
    ),
    children: [{ index: true, element: withSuspense(<BillingStatusPage mode="success" />) }],
  },
  {
    path: '/billing/pending',
    element: (
      <ProtectedRoute>
        {withSuspense(<DashboardLayout />)}
      </ProtectedRoute>
    ),
    children: [{ index: true, element: withSuspense(<BillingStatusPage mode="pending" />) }],
  },
  {
    path: '/billing/failed',
    element: (
      <ProtectedRoute>
        {withSuspense(<DashboardLayout />)}
      </ProtectedRoute>
    ),
    children: [{ index: true, element: withSuspense(<BillingStatusPage mode="failed" />) }],
  },
  {
    path: '/settings/billing',
    element: (
      <ProtectedRoute>
        {withSuspense(<DashboardLayout />)}
      </ProtectedRoute>
    ),
    children: [{ index: true, element: withSuspense(<BillingSettingsPage />) }],
  },
  {
    path: '/settings',
    element: <Navigate to="/app/settings" replace />,
  },
  {
    path: '/organization',
    element: <Navigate to="/app/organization" replace />,
  },
  {
    path: '/operations',
    element: <Navigate to="/app/management" replace />,
  },
  {
    path: '/management',
    element: <Navigate to="/app/management" replace />,
  },

  // Authenticated Protected SaaS Application Workspace
  {
    path: '/app',
    element: (
      <ProtectedRoute>
        {withSuspense(<DashboardLayout />)}
      </ProtectedRoute>
    ),
    children: [
      {
        index: true,
        element: withSuspense(<RoleDashboardRouter />),
      },
      {
        path: 'meetings',
        element: withSuspense(<MeetingsPage />),
      },
      {
        path: 'meetings/:id',
        element: withSuspense(<MeetingDetailPage />),
      },
      {
        path: 'action-items',
        element: withSuspense(<ActionItemsPage />),
      },
      {
        path: 'insights',
        element: withSuspense(<InsightsPage />),
      },
      {
        path: 'settings',
        element: withSuspense(<SettingsPage />),
      },
      {
        path: 'organization',
        element: (
          <ProtectedRoute>
            {withSuspense(<OrganizationPage />)}
          </ProtectedRoute>
        ),
      },
      {
        path: 'management',
        element: (
          <ProtectedRoute>
            {withSuspense(<OperationsPage />)}
          </ProtectedRoute>
        ),
      },
      {
        path: 'operations',
        element: (
          <ProtectedRoute>
            {withSuspense(<OperationsPage />)}
          </ProtectedRoute>
        ),
      },
      {
        path: '*',
        element: withSuspense(<NotFoundPage />),
      },
    ],
  },

  // Catch-all
  {
    path: '*',
    element: withSuspense(<NotFoundPage />),
  },
]);
