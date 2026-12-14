import React, { useState } from 'react';
import { useNavigate, NavLink } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { registerUser, clearAuthError, AuthErrorPayload } from '../slices/authSlice';
import {
  Radio,
  ArrowRight,
  Loader2,
  AlertCircle,
  Eye,
  EyeOff,
  ShieldCheck,
} from 'lucide-react';

const EMAIL_REGEX = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

export const RegisterPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { error } = useAppSelector((state) => state.auth);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [organization, setOrganization] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [generalError, setGeneralError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const clearFieldError = (fieldName: string) => {
    setFieldErrors((prev) => {
      if (!prev[fieldName]) return prev;
      const next = { ...prev };
      delete next[fieldName];
      return next;
    });
    if (generalError) {
      setGeneralError(null);
    }
    if (error) {
      dispatch(clearAuthError());
    }
  };

  const validateForm = (): Record<string, string> => {
    const errors: Record<string, string> = {};
    const trimmedName = fullName.trim();
    const trimmedEmail = email.trim();
    const trimmedOrg = organization.trim();

    // Full name validation
    if (!trimmedName) {
      errors.fullName = 'Full name is required.';
    } else if (trimmedName.length < 2 || trimmedName.length > 100) {
      errors.fullName = 'Full name must be between 2 and 100 characters.';
    }

    // Email validation
    if (!trimmedEmail) {
      errors.email = 'Email address is required.';
    } else if (!EMAIL_REGEX.test(trimmedEmail)) {
      errors.email = 'Please enter a valid email address.';
    } else if (trimmedEmail.length > 255) {
      errors.email = 'Email must not exceed 255 characters.';
    }

    // Organization validation
    if (!trimmedOrg) {
      errors.organization = 'Organization / team name is required.';
    } else if (trimmedOrg.length > 100) {
      errors.organization = 'Organization name must not exceed 100 characters.';
    }

    // Password validation
    if (!password) {
      errors.password = 'Password is required.';
    } else if (password.length < 8) {
      errors.password = 'Password must be at least 8 characters in length.';
    } else if (password.length > 100) {
      errors.password = 'Password must not exceed 100 characters.';
    }

    // Confirm password validation
    if (!confirmPassword) {
      errors.confirmPassword = 'Please confirm your password.';
    } else if (password !== confirmPassword) {
      errors.confirmPassword = 'Passwords do not match.';
    }

    return errors;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isSubmitting) return;

    setGeneralError(null);
    setFieldErrors({});

    // Client-side validation before making any API call
    const clientValidationErrors = validateForm();
    if (Object.keys(clientValidationErrors).length > 0) {
      setFieldErrors(clientValidationErrors);
      setGeneralError('Please correct the highlighted fields.');
      return;
    }

    setIsSubmitting(true);
    const result = await dispatch(
      registerUser({
        fullName: fullName.trim(),
        email: email.trim().toLowerCase(),
        password,
        organization: organization.trim(),
      })
    );
    setIsSubmitting(false);

    if (registerUser.fulfilled.match(result)) {
      navigate('/verify-email', {
        replace: true,
        state: {
          email: result.payload.data.email,
          challengeId: result.payload.data.verificationChallengeId,
          emailStatus: result.payload.data.emailStatus,
          resendCooldownSeconds: result.payload.data.resendAvailableInSeconds,
        },
      });
      return;
    }

    if (registerUser.rejected.match(result)) {
      const payload = result.payload as AuthErrorPayload | undefined;
      const statusCode = payload?.statusCode;
      const errorCode = payload?.errorCode;

      // 409 Conflict - Duplicate Email Handling
      if (statusCode === 409 || errorCode === 'EMAIL_ALREADY_EXISTS') {
        const duplicateMsg =
          payload?.fieldErrors?.email ||
          'This email is already registered.';
        setFieldErrors({ email: duplicateMsg });
        setGeneralError(
          payload?.message ||
          'An account with this email already exists. Please log in or use another email.'
        );
        return;
      }

      // 400 Bad Request - Validation Errors
      if (statusCode === 400) {
        const rawErrors = payload?.fieldErrors || {};
        const mappedErrors: Record<string, string> = {};

        if (rawErrors.fullName) mappedErrors.fullName = rawErrors.fullName;
        if (rawErrors.email) mappedErrors.email = rawErrors.email;
        if (rawErrors.password) mappedErrors.password = rawErrors.password;
        if (rawErrors.confirmPassword) mappedErrors.confirmPassword = rawErrors.confirmPassword;
        if (rawErrors.organization || rawErrors.name || rawErrors.slug) {
          mappedErrors.organization = rawErrors.organization || rawErrors.name || rawErrors.slug;
        }

        const visibleCount = Object.keys(mappedErrors).length;

        if (visibleCount > 0) {
          setFieldErrors(mappedErrors);
          setGeneralError(payload?.message || 'Please correct the highlighted fields.');
        } else {
          // If the backend sent a 400 with unmapped field errors or generic message
          const errorDetail = Object.values(rawErrors).join('. ');
          setGeneralError(
            errorDetail ||
            (payload?.message && payload.message !== 'Please correct the highlighted fields.'
              ? payload.message
              : 'Invalid request data. Please check your inputs and try again.')
          );
        }
        return;
      }

      // 401 Unauthorized
      if (statusCode === 401) {
        setGeneralError(payload?.message || 'Authentication failed. Please verify your credentials.');
        return;
      }

      // 429 Too Many Requests
      if (statusCode === 429) {
        setGeneralError('Too many attempts. Please slow down and try again later.');
        return;
      }

      // 500+ Internal Server Error
      if (statusCode && statusCode >= 500) {
        setGeneralError('Something went wrong. Please try again later.');
        return;
      }

      // Network / Connectivity failure
      if (payload?.isNetworkError || statusCode === 0) {
        setGeneralError('Unable to connect to the server. Please check your connection.');
        return;
      }

      // Generic fallback
      setGeneralError(payload?.message || 'An unexpected error occurred. Please try again.');
    }
  };

  const activeGeneralError = generalError || error;

  return (
    <div className="min-h-screen flex flex-col justify-center items-center px-4 py-12 bg-white dark:bg-[#0B101E] text-[#171B2B] dark:text-[#F8FAFC] transition-colors selection:bg-[#60B1FF]/30 selection:text-[#171B2B] relative overflow-hidden">
      {/* Ambient Lighting */}
      <div
        className="absolute top-10 left-1/2 -translate-x-1/2 w-96 h-96 rounded-full opacity-35 dark:opacity-20 blur-[100px] pointer-events-none"
        style={{
          background: 'radial-gradient(circle, #319AFF 0%, rgba(0, 132, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />

      <div className="w-full max-w-md space-y-6 relative z-10">
        {/* Brand Header */}
        <div className="text-center space-y-2">
          <NavLink
            to="/"
            className="inline-flex items-center justify-center w-12 h-12 rounded-2xl bg-gradient-to-br from-[#0084FF] to-[#319AFF] text-white shadow-lg mb-2 hover:scale-105 transition-transform"
          >
            <Radio className="w-6 h-6 stroke-[2.5]" />
          </NavLink>
          <h1 className="font-display text-3xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
            Create your workspace
          </h1>
          <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
            Set up StandNote 2.0 for your engineering or executive team
          </p>
        </div>

        {/* Card in Liquid Glass */}
        <div className="glass-elevated p-6 sm:p-8 space-y-5 rounded-2xl shadow-xl border border-black/5 dark:border-white/10">
          {activeGeneralError && (
            <div className="p-3 rounded-xl bg-[#DC2626]/10 border border-[#DC2626]/20 text-[#DC2626] text-xs flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{activeGeneralError}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-[#667085] dark:text-[#94A3B8] mb-1.5">
                Full Name
              </label>
              <input
                type="text"
                disabled={isSubmitting}
                value={fullName}
                onChange={(e) => {
                  setFullName(e.target.value);
                  clearFieldError('fullName');
                }}
                placeholder="Elena Rostova"
                className={`glass-recessed w-full px-3.5 py-2.5 text-xs text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none transition-colors ${
                  fieldErrors.fullName
                    ? '!border-[#DC2626] !ring-1 !ring-[#DC2626] bg-[#DC2626]/5'
                    : 'focus:!border-[#0084FF] focus:!ring-1 focus:!ring-[#0084FF]'
                }`}
              />
              {fieldErrors.fullName && (
                <p className="mt-1.5 text-[11px] text-[#DC2626] font-medium flex items-center gap-1.5">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{fieldErrors.fullName}</span>
                </p>
              )}
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#667085] dark:text-[#94A3B8] mb-1.5">
                Work Email Address
              </label>
              <input
                type="email"
                disabled={isSubmitting}
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value);
                  clearFieldError('email');
                }}
                placeholder="elena@company.com"
                className={`glass-recessed w-full px-3.5 py-2.5 text-xs text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none transition-colors ${
                  fieldErrors.email
                    ? '!border-[#DC2626] !ring-1 !ring-[#DC2626] bg-[#DC2626]/5'
                    : 'focus:!border-[#0084FF] focus:!ring-1 focus:!ring-[#0084FF]'
                }`}
              />
              {fieldErrors.email && (
                <p className="mt-1.5 text-[11px] text-[#DC2626] font-medium flex items-center gap-1.5">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{fieldErrors.email}</span>
                </p>
              )}
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#667085] dark:text-[#94A3B8] mb-1.5">
                Organization / Team Name
              </label>
              <input
                type="text"
                disabled={isSubmitting}
                value={organization}
                onChange={(e) => {
                  setOrganization(e.target.value);
                  clearFieldError('organization');
                }}
                placeholder="Apex Engineering Labs"
                className={`glass-recessed w-full px-3.5 py-2.5 text-xs text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none transition-colors ${
                  fieldErrors.organization
                    ? '!border-[#DC2626] !ring-1 !ring-[#DC2626] bg-[#DC2626]/5'
                    : 'focus:!border-[#0084FF] focus:!ring-1 focus:!ring-[#0084FF]'
                }`}
              />
              {fieldErrors.organization && (
                <p className="mt-1.5 text-[11px] text-[#DC2626] font-medium flex items-center gap-1.5">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{fieldErrors.organization}</span>
                </p>
              )}
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#667085] dark:text-[#94A3B8] mb-1.5">
                Password (min 8 characters)
              </label>
              <div className="relative">
                <input
                  type={showPassword ? 'text' : 'password'}
                  disabled={isSubmitting}
                  value={password}
                  onChange={(e) => {
                    const newPassword = e.target.value;
                    setPassword(newPassword);
                    clearFieldError('password');
                    if (confirmPassword && confirmPassword === newPassword) {
                      clearFieldError('confirmPassword');
                    }
                  }}
                  className={`glass-recessed w-full px-3.5 py-2.5 pr-10 text-xs text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none transition-colors ${
                    fieldErrors.password
                      ? '!border-[#DC2626] !ring-1 !ring-[#DC2626] bg-[#DC2626]/5'
                      : 'focus:!border-[#0084FF] focus:!ring-1 focus:!ring-[#0084FF]'
                  }`}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC] p-1.5"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
              {fieldErrors.password && (
                <p className="mt-1.5 text-[11px] text-[#DC2626] font-medium flex items-center gap-1.5">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{fieldErrors.password}</span>
                </p>
              )}
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#667085] dark:text-[#94A3B8] mb-1.5">
                Confirm Password
              </label>
              <input
                type={showPassword ? 'text' : 'password'}
                disabled={isSubmitting}
                value={confirmPassword}
                onChange={(e) => {
                  setConfirmPassword(e.target.value);
                  clearFieldError('confirmPassword');
                }}
                className={`glass-recessed w-full px-3.5 py-2.5 text-xs text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none transition-colors ${
                  fieldErrors.confirmPassword
                    ? '!border-[#DC2626] !ring-1 !ring-[#DC2626] bg-[#DC2626]/5'
                    : 'focus:!border-[#0084FF] focus:!ring-1 focus:!ring-[#0084FF]'
                }`}
              />
              {fieldErrors.confirmPassword && (
                <p className="mt-1.5 text-[11px] text-[#DC2626] font-medium flex items-center gap-1.5">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{fieldErrors.confirmPassword}</span>
                </p>
              )}
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="glass-btn-primary w-full py-3 px-4 text-xs flex items-center justify-center gap-2 disabled:opacity-50"
            >
              {isSubmitting ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span>Creating Organization...</span>
                </>
              ) : (
                <>
                  <span>Create Workspace</span>
                  <ArrowRight className="w-4 h-4 stroke-[2.5]" />
                </>
              )}
            </button>
          </form>

          <div className="text-center pt-2 text-xs text-[#667085] dark:text-[#94A3B8]">
            Already have an organization?{' '}
            <NavLink to="/login" className="font-semibold text-[#0084FF] dark:text-[#60B1FF] hover:underline">
              Sign in here
            </NavLink>
          </div>
        </div>

        <div className="text-center text-[11px] text-[#667085] dark:text-[#94A3B8] flex items-center justify-center gap-1.5">
          <ShieldCheck className="w-3.5 h-3.5 text-[#0084FF] dark:text-[#60B1FF]" />
          <span>Server-Authoritative RBAC · Zero AI Training On Your Data</span>
        </div>
      </div>
    </div>
  );
};
