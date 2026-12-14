import React, { useEffect, useState } from 'react';
import { NavLink, useNavigate, useSearchParams } from 'react-router-dom';
import { AlertCircle, Building2, CheckCircle2, Loader2, Radio } from 'lucide-react';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { bootstrapAuthSession } from '../../auth/slices/authSlice';
import { invitationApi, InvitationPreviewResponse } from '../../../lib/api/invitation-api';

export const AcceptInvitationPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { user, status } = useAppSelector((state) => state.auth);

  const [token] = useState<string>(
    () => searchParams.get('token') || sessionStorage.getItem('standnote_pending_invitation_token') || ''
  );
  const [preview, setPreview] = useState<InvitationPreviewResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [actionPending, setActionPending] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  useEffect(() => {
    if (token) {
      sessionStorage.setItem('standnote_pending_invitation_token', token);
    }
    if (searchParams.get('token')) {
      window.history.replaceState({}, document.title, '/invitations/accept');
    }
  }, [token, searchParams]);

  useEffect(() => {
    if (status === 'INITIALIZING') {
      dispatch(bootstrapAuthSession());
    }
  }, [dispatch, status]);

  useEffect(() => {
    if (!token) {
      setErrorMessage('Missing invitation token.');
      setLoading(false);
      return;
    }

    let active = true;
    setLoading(true);
    invitationApi
      .preview(token)
      .then((res) => {
        if (active) setPreview(res);
      })
      .catch((err: any) => {
        if (active) setErrorMessage(err?.message || 'This invitation link is invalid.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [token]);

  const handleAccept = async () => {
    if (!token || actionPending) return;
    setActionPending(true);
    setErrorMessage(null);
    try {
      const res = await invitationApi.accept(token);
      sessionStorage.removeItem('standnote_pending_invitation_token');
      await dispatch(bootstrapAuthSession());
      setSuccessMessage(res.message);
    } catch (err: any) {
      setErrorMessage(err?.message || 'Unable to accept invitation.');
    } finally {
      setActionPending(false);
    }
  };

  const handleDecline = async () => {
    if (!token || actionPending) return;
    setActionPending(true);
    setErrorMessage(null);
    try {
      const res = await invitationApi.decline(token);
      sessionStorage.removeItem('standnote_pending_invitation_token');
      setSuccessMessage(res.message);
    } catch (err: any) {
      setErrorMessage(err?.message || 'Unable to decline invitation.');
    } finally {
      setActionPending(false);
    }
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
          <h1 className="font-heading text-2xl font-bold tracking-tight">Workspace Invitation</h1>
        </div>

        <div className="glass-elevated p-6 sm:p-8 space-y-5 rounded-2xl shadow-xl border border-black/5 dark:border-white/10">
          {loading ? (
            <div className="flex flex-col items-center py-6 gap-2">
              <Loader2 className="w-6 h-6 animate-spin text-[#0084FF]" />
              <p className="text-xs text-[#667085]">Loading invitation details...</p>
            </div>
          ) : successMessage ? (
            <div className="text-center space-y-4">
              <div className="mx-auto w-12 h-12 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center">
                <CheckCircle2 className="w-6 h-6" />
              </div>
              <p className="text-sm font-medium">{successMessage}</p>
              <button
                type="button"
                onClick={() => navigate(user ? '/app' : '/login', { replace: true })}
                className="w-full glass-btn-primary py-2.5 text-sm font-semibold"
              >
                {user ? 'Open Workspace' : 'Sign In'}
              </button>
            </div>
          ) : (
            <>
              {errorMessage && (
                <div className="p-3 rounded-xl bg-[#DC2626]/10 border border-[#DC2626]/20 text-[#DC2626] text-xs flex items-start gap-2">
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                  <span>{errorMessage}</span>
                </div>
              )}

              {preview && (
                <div className="space-y-4">
                  <div className="p-4 rounded-xl bg-[#F7FAFF] dark:bg-white/5 border border-black/5 dark:border-white/10 space-y-2">
                    <div className="flex items-center gap-2 text-sm font-semibold">
                      <Building2 className="w-4 h-4 text-[#0084FF]" />
                      <span>{preview.organizationName}</span>
                    </div>
                    <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
                      Invited by <strong>{preview.inviterName}</strong> as <strong>{preview.role}</strong>
                    </p>
                    <p className="text-[11px] text-[#667085]">
                      Status: {preview.status} • Expires {new Date(preview.expiresAt).toLocaleString()}
                    </p>
                  </div>

                  {preview.status !== 'PENDING' || preview.expired ? (
                    <p className="text-xs text-center text-[#667085]">
                      This invitation is no longer active ({preview.status}).
                    </p>
                  ) : user ? (
                    <div className="flex gap-3">
                      <button
                        type="button"
                        onClick={handleDecline}
                        disabled={actionPending}
                        className="flex-1 py-2.5 px-4 rounded-xl border border-black/10 dark:border-white/10 text-xs font-semibold"
                      >
                        Decline
                      </button>
                      <button
                        type="button"
                        onClick={handleAccept}
                        disabled={actionPending}
                        className="flex-1 glass-btn-primary py-2.5 px-4 text-xs font-semibold flex items-center justify-center gap-2"
                      >
                        {actionPending && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                        <span>Accept Invitation</span>
                      </button>
                    </div>
                  ) : (
                    <div className="space-y-2.5">
                      <p className="text-xs text-center text-[#667085]">
                        Sign in or create a verified account with the invited email address to accept.
                      </p>
                      <div className="flex gap-3">
                        <button
                          type="button"
                          onClick={() => navigate('/login')}
                          className="flex-1 glass-btn-primary py-2.5 text-xs font-semibold"
                        >
                          Sign In
                        </button>
                        <button
                          type="button"
                          onClick={() => navigate('/register')}
                          className="flex-1 py-2.5 rounded-xl border border-black/10 dark:border-white/10 text-xs font-semibold"
                        >
                          Sign Up
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
};
