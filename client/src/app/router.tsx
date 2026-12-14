import React from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';
import { PublicLayout } from '../components/layout/PublicLayout';
import { LandingPage } from '../features/marketing/pages/LandingPage';
import { FeaturesPage } from '../features/marketing/pages/FeaturesPage';
import { HowItWorksPage } from '../features/marketing/pages/HowItWorksPage';
import { PricingPage } from '../features/marketing/pages/PricingPage';
import { LoginPage } from '../features/auth/pages/LoginPage';
import { RegisterPage } from '../features/auth/pages/RegisterPage';
import { VerifyEmailPage } from '../features/auth/pages/VerifyEmailPage';
import { AcceptInvitationPage } from '../features/auth/pages/AcceptInvitationPage';
import { ProtectedRoute } from '../features/auth/ProtectedRoute';
import { DashboardLayout } from '../components/layout/DashboardLayout';
import { RoleDashboardRouter } from '../features/dashboard/pages/RoleDashboardRouter';
import { MeetingsPage } from '../features/meetings/pages/MeetingsPage';
import { MeetingDetailPage } from '../features/meetings/pages/MeetingDetailPage';
import { ActionItemsPage } from '../features/action-items/pages/ActionItemsPage';
import { InsightsPage } from '../features/insights/pages/InsightsPage';
import { SettingsPage } from '../features/settings/pages/SettingsPage';
import { OrganizationPage } from '../features/organization/pages/OrganizationPage';
import { OperationsPage } from '../features/management/pages/OperationsPage';
import { NotFoundPage } from '../features/auth/pages/NotFoundPage';
import { BillingCheckoutPage } from '../features/billing/pages/BillingCheckoutPage';
import { BillingSettingsPage } from '../features/billing/pages/BillingSettingsPage';
import { BillingStatusPage } from '../features/billing/pages/BillingStatusPage';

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
        element: <FeaturesPage />,
      },
      {
        path: 'how-it-works',
        element: <HowItWorksPage />,
      },
      {
        path: 'pricing',
        element: <PricingPage />,
      },
    ],
  },

  // Public Authentication Pages
  {
    path: '/login',
    element: <LoginPage />,
  },
  {
    path: '/register',
    element: <RegisterPage />,
  },
  {
    path: '/verify-email',
    element: <VerifyEmailPage />,
  },
  {
    path: '/invitations/accept',
    element: <AcceptInvitationPage />,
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
    children: [{ index: true, element: <PricingPage /> }],
  },
  {
    path: '/billing/checkout',
    element: (
      <ProtectedRoute>
        <DashboardLayout />
      </ProtectedRoute>
    ),
    children: [{ index: true, element: <BillingCheckoutPage /> }],
  },
  {
    path: '/billing/success',
    element: (
      <ProtectedRoute>
        <DashboardLayout />
      </ProtectedRoute>
    ),
    children: [{ index: true, element: <BillingStatusPage mode="success" /> }],
  },
  {
    path: '/billing/pending',
    element: (
      <ProtectedRoute>
        <DashboardLayout />
      </ProtectedRoute>
    ),
    children: [{ index: true, element: <BillingStatusPage mode="pending" /> }],
  },
  {
    path: '/billing/failed',
    element: (
      <ProtectedRoute>
        <DashboardLayout />
      </ProtectedRoute>
    ),
    children: [{ index: true, element: <BillingStatusPage mode="failed" /> }],
  },
  {
    path: '/settings/billing',
    element: (
      <ProtectedRoute>
        <DashboardLayout />
      </ProtectedRoute>
    ),
    children: [{ index: true, element: <BillingSettingsPage /> }],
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
        <DashboardLayout />
      </ProtectedRoute>
    ),
    children: [
      {
        index: true,
        element: <RoleDashboardRouter />,
      },
      {
        path: 'meetings',
        element: <MeetingsPage />,
      },
      {
        path: 'meetings/:id',
        element: <MeetingDetailPage />,
      },
      {
        path: 'action-items',
        element: <ActionItemsPage />,
      },
      {
        path: 'insights',
        element: <InsightsPage />,
      },
      {
        path: 'settings',
        element: <SettingsPage />,
      },
      {
        path: 'organization',
        element: (
          <ProtectedRoute>
            <OrganizationPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'management',
        element: (
          <ProtectedRoute>
            <OperationsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'operations',
        element: (
          <ProtectedRoute>
            <OperationsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '*',
        element: <NotFoundPage />,
      },
    ],
  },

  // Catch-all
  {
    path: '*',
    element: <NotFoundPage />,
  },
]);
