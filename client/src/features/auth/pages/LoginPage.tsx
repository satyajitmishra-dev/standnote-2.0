import React, { useState } from 'react';
import { useNavigate, useLocation, NavLink } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { loginUser, clearAuthError, AuthErrorPayload } from '../slices/authSlice';
import {
  Radio,
  ArrowRight,
  Loader2,
  AlertCircle,
  Eye,
  EyeOff,
  ShieldCheck,
  Lock,
} from 'lucide-react';

export const LoginPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const { error } = useAppSelector((state) => state.auth);

  const [email, setEmail] = useState('satyajit@standnote.internal');
  const [password, setPassword] = useState('password123');
  const [showPassword, setShowPassword] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const from = (location.state as any)?.from?.pathname || '/app';

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim() || !password) return;

    setIsSubmitting(true);
    const result = await dispatch(loginUser({ email: email.trim(), password }));
    setIsSubmitting(false);

    if (loginUser.fulfilled.match(result)) {
      if (localStorage.getItem('standnote_ext_guide_dismissed') !== 'true') {
        sessionStorage.setItem('standnote_show_ext_guide', '1');
      }
      const pendingInviteToken = sessionStorage.getItem('standnote_pending_invitation_token');
      if (pendingInviteToken) {
        navigate(`/invitations/accept?token=${encodeURIComponent(pendingInviteToken)}`, { replace: true });
        return;
      }
      navigate(from, { replace: true });
      return;
    }

    if (loginUser.rejected.match(result)) {
      const payload = result.payload as AuthErrorPayload | undefined;
      if (payload?.errorCode === 'EMAIL_NOT_VERIFIED') {
        navigate('/verify-email', {
          state: { email: email.trim().toLowerCase(), fromUnverifiedLogin: true },
        });
      }
    }
  };

  return (
    <div className="min-h-screen flex flex-col justify-center items-center px-4 py-12 bg-white dark:bg-[#0B101E] text-[#171B2B] dark:text-[#F8FAFC] transition-colors selection:bg-[#60B1FF]/30 selection:text-[#171B2B] relative overflow-hidden">
      {/* Ambient Electric Blue Lighting */}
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
          <h1 className="font-heading text-3xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
            Sign in to StandNote
          </h1>
          <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
            Enter your workspace credentials to access your meeting intelligence
          </p>
        </div>

        {/* Clean Login Form Card in Liquid Glass */}
        <div className="glass-elevated p-6 sm:p-8 space-y-5 rounded-2xl shadow-xl border border-black/5 dark:border-white/10">
          {error && (
            <div className="p-3 rounded-xl bg-[#DC2626]/10 border border-[#DC2626]/20 text-[#DC2626] text-xs flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-[#667085] dark:text-[#94A3B8] mb-1.5">
                Work Email Address
              </label>
              <input
                type="email"
                required
                autoComplete="email"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value);
                  if (error) dispatch(clearAuthError());
                }}
                placeholder="name@organization.com"
                className="glass-recessed w-full px-3.5 py-2.5 text-xs text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none focus:border-[#0084FF]"
              />
            </div>

            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="block text-xs font-semibold text-[#667085] dark:text-[#94A3B8]">
                  Password
                </label>
              </div>
              <div className="relative">
                <input
                  type={showPassword ? 'text' : 'password'}
                  required
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => {
                    setPassword(e.target.value);
                    if (error) dispatch(clearAuthError());
                  }}
                  className="glass-recessed w-full px-3.5 py-2.5 pr-10 text-xs text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none focus:border-[#0084FF]"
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
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="glass-btn-primary w-full py-3 px-4 text-xs flex items-center justify-center gap-2 disabled:opacity-50"
            >
              {isSubmitting ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span>Verifying Session...</span>
                </>
              ) : (
                <>
                  <span>Sign In</span>
                  <ArrowRight className="w-4 h-4 stroke-[2.5]" />
                </>
              )}
            </button>
          </form>

          {/* Secure Workspace Helper Note */}
          <div className="p-3 rounded-xl glass-recessed text-[11px] text-[#667085] dark:text-[#94A3B8] space-y-1">
            <div className="flex items-center gap-1.5 font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
              <Lock className="w-3.5 h-3.5 text-[#0084FF] dark:text-[#60B1FF]" />
              <span>Server-Authoritative Authentication</span>
            </div>
            <p>
              Your authorization role and workspace entitlements are evaluated securely by the backend
              upon sign-in.
            </p>
          </div>

          <div className="text-center pt-1 text-xs text-[#667085] dark:text-[#94A3B8]">
            Don't have an account?{' '}
            <NavLink to="/register" className="font-semibold text-[#0084FF] dark:text-[#60B1FF] hover:underline">
              Create an organization
            </NavLink>
          </div>
        </div>

        <div className="text-center text-[11px] text-[#667085] dark:text-[#94A3B8] flex items-center justify-center gap-1.5">
          <ShieldCheck className="w-3.5 h-3.5 text-[#0084FF] dark:text-[#60B1FF]" />
          <span>Spring Security Bearer · Multi-Tenant Workspace</span>
        </div>
      </div>
    </div>
  );
};
