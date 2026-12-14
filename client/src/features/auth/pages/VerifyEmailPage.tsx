import React, { useEffect, useState } from 'react';
import { NavLink, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Loader2, MailCheck, Radio, RefreshCw } from 'lucide-react';
import { authApi } from '../../../lib/api/auth-api';

interface VerifyLocationState {
  email?: string;
  challengeId?: string;
  emailStatus?: string;
  resendCooldownSeconds?: number;
  fromUnverifiedLogin?: boolean;
}

export const VerifyEmailPage: React.FC = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const state = (location.state as VerifyLocationState | null) ?? {};

  const [linkToken, setLinkToken] = useState<string | null>(() => searchParams.get('token'));
  const [email, setEmail] = useState(state.email ?? '');
  const [challengeId] = useState(state.challengeId ?? '');
  const [otp, setOtp] = useState('');
  const [cooldown, setCooldown] = useState(state.resendCooldownSeconds ?? 0);

  const [isVerifying, setIsVerifying] = useState(false);
  const [isResending, setIsResending] = useState(false);
  const [verified, setVerified] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [infoMessage, setInfoMessage] = useState<string | null>(() => {
    if (state.fromUnverifiedLogin) {
      return 'Please verify your email address before signing in.';
    }
    if (state.challengeId) {
      return 'Your account has been created. Your verification email is being prepared.';
    }
    return null;
  });

  // Strip raw verification token from visible URL immediately (anti-leakage)
  useEffect(() => {
    if (searchParams.get('token')) {
      window.history.replaceState({}, document.title, '/verify-email');
    }
  }, [searchParams]);

  useEffect(() => {
    if (cooldown <= 0) return;
    const timer = window.setInterval(() => {
      setCooldown((prev) => Math.max(0, prev - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [cooldown]);

  const handleVerifyLink = async () => {
    if (!linkToken || isVerifying) return;
    setIsVerifying(true);
    setErrorMessage(null);
    try {
      await authApi.verifyLink(linkToken);
      setVerified(true);
      setLinkToken(null);
    } catch (err: any) {
      setErrorMessage(err?.message || 'Unable to verify this link. Please request a new verification email.');
    } finally {
      setIsVerifying(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    const cleanedOtp = otp.replace(/\D/g, '').slice(0, 6);
    if (!challengeId || cleanedOtp.length !== 6 || isVerifying) {
      setErrorMessage('Please enter the 6-digit verification code.');
      return;
    }

    setIsVerifying(true);
    setErrorMessage(null);
    try {
      await authApi.verifyOtp(challengeId, cleanedOtp);
      setVerified(true);
    } catch (err: any) {
      setErrorMessage(err?.message || 'The code you entered is incorrect. Please try again.');
    } finally {
      setIsVerifying(false);
    }
  };

  const handleResend = async () => {
    if (!email.trim() || cooldown > 0 || isResending) return;
    setIsResending(true);
    setErrorMessage(null);
    try {
      const res = await authApi.resendVerification(email.trim().toLowerCase());
      setInfoMessage(res.message);
      setCooldown(60);
    } catch (err: any) {
      setErrorMessage(err?.message || 'Please wait before requesting another verification email.');
    } finally {
      setIsResending(false);
    }
  };

  const handleGoToLogin = () => {
    navigate('/login', { replace: true });
  };

  return (
    <div className="min-h-screen flex flex-col justify-center items-center px-4 py-12 bg-white dark:bg-[#0B101E] text-[#171B2B] dark:text-[#F8FAFC]">
      <div className="w-full max-w-md space-y-6">
        <div className="text-center space-y-2">
          <NavLink
            to="/"
            className="inline-flex items-center justify-center w-12 h-12 rounded-2xl bg-gradient-to-br from-[#0084FF] to-[#319AFF] text-white shadow-lg mb-2"
          >
            <Radio className="w-6 h-6 stroke-[2.5]" />
          </NavLink>
          <h1 className="font-heading text-2xl font-bold tracking-tight">Verify your email</h1>
          {email && (
            <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
              Verification for <span className="font-semibold text-[#171B2B] dark:text-[#F8FAFC]">{email}</span>
            </p>
          )}
        </div>

        <div className="glass-elevated p-6 sm:p-8 space-y-5 rounded-2xl shadow-xl border border-black/5 dark:border-white/10">
          {verified ? (
            <div className="text-center space-y-4">
              <div className="mx-auto w-12 h-12 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center">
                <CheckCircle2 className="w-6 h-6" />
              </div>
              <p className="text-sm font-medium">
                Your email has been verified. You can now sign in to StandNote.
              </p>
              <button
                type="button"
                onClick={handleGoToLogin}
                className="w-full glass-btn-primary py-2.5 text-sm font-semibold"
              >
                Continue to Sign In
              </button>
            </div>
          ) : (
            <>
              {infoMessage && (
                <div className="p-3 rounded-xl bg-[#0084FF]/10 border border-[#0084FF]/20 text-xs flex items-start gap-2">
                  <MailCheck className="w-4 h-4 text-[#0084FF] shrink-0 mt-0.5" />
                  <span>{infoMessage}</span>
                </div>
              )}

              {errorMessage && (
                <div className="p-3 rounded-xl bg-[#DC2626]/10 border border-[#DC2626]/20 text-[#DC2626] text-xs flex items-start gap-2">
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                  <span>{errorMessage}</span>
                </div>
              )}

              {linkToken ? (
                <div className="space-y-4 text-center">
                  <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
                    Click the button below to confirm and verify your email address.
                  </p>
                  <button
                    type="button"
                    onClick={handleVerifyLink}
                    disabled={isVerifying}
                    className="w-full glass-btn-primary py-2.5 text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-60"
                  >
                    {isVerifying && <Loader2 className="w-4 h-4 animate-spin" />}
                    <span>Verify Email</span>
                  </button>
                </div>
              ) : (
                <>
                  {challengeId && (
                    <form onSubmit={handleVerifyOtp} className="space-y-4">
                      <div>
                        <label htmlFor="otp-input" className="block text-xs font-semibold text-[#667085] mb-1.5">
                          6-Digit Verification Code
                        </label>
                        <input
                          id="otp-input"
                          type="text"
                          inputMode="numeric"
                          autoComplete="one-time-code"
                          maxLength={6}
                          value={otp}
                          onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                          placeholder="000000"
                          className="w-full text-center tracking-[0.5em] font-mono text-lg py-2.5 rounded-xl border border-black/10 dark:border-white/10 bg-[#F7FAFF] dark:bg-[#0B101E] outline-none focus:border-[#0084FF]"
                        />
                      </div>

                      <button
                        type="submit"
                        disabled={isVerifying || otp.length !== 6}
                        className="w-full glass-btn-primary py-2.5 text-sm font-semibold flex items-center justify-center gap-2 disabled:opacity-60"
                      >
                        {isVerifying && <Loader2 className="w-4 h-4 animate-spin" />}
                        <span>Verify Code</span>
                      </button>
                    </form>
                  )}

                  <div className="space-y-3 pt-2 border-t border-black/5 dark:border-white/10">
                    {!state.email && (
                      <div>
                        <label htmlFor="resend-email" className="block text-xs font-semibold text-[#667085] mb-1">
                          Email Address
                        </label>
                        <input
                          id="resend-email"
                          type="email"
                          value={email}
                          onChange={(e) => setEmail(e.target.value)}
                          placeholder="you@company.com"
                          className="w-full px-3 py-2 text-xs rounded-xl border border-black/10 dark:border-white/10 bg-[#F7FAFF] dark:bg-[#0B101E] outline-none focus:border-[#0084FF]"
                        />
                      </div>
                    )}

                    <button
                      type="button"
                      onClick={handleResend}
                      disabled={!email.trim() || cooldown > 0 || isResending}
                      className="w-full py-2 px-3 rounded-xl border border-black/10 dark:border-white/10 text-xs font-medium flex items-center justify-center gap-1.5 hover:border-[#0084FF] disabled:opacity-50"
                    >
                      <RefreshCw className={`w-3.5 h-3.5 ${isResending ? 'animate-spin' : ''}`} />
                      <span>
                        {cooldown > 0
                          ? `Resend verification email (${cooldown}s)`
                          : 'Resend verification email'}
                      </span>
                    </button>
                    <p className="text-[11px] text-center text-[#667085]">
                      Check your spam folder if you do not see the email within a minute.
                    </p>
                  </div>
                </>
              )}

              <div className="text-center pt-2">
                <NavLink to="/login" className="text-xs font-medium text-[#0084FF] hover:underline">
                  Back to Sign In
                </NavLink>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
};
