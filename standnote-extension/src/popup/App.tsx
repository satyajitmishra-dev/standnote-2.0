import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Radio,
  ExternalLink,
  LogOut,
  Building2,
  Loader2,
  AlertCircle,
  Lock,
  Mail,
  Video,
  Mic,
  MicOff,
  RefreshCw,
  ShieldCheck,
  Square,
  Check,
  Sparkles,
  Eye,
  EyeOff,
  LayoutDashboard,
  ChevronRight,
  Sun,
  Moon,
  Cloud,
} from 'lucide-react';
import { authService } from '../auth/auth-service';
import { ApiClientError, onSessionExpired } from '../api/http-client';
import { WEB_APP_URL } from '../constants/config';
import { detectActiveTabMeeting } from '../meeting/meeting-detector';
import {
  getRecordingState,
  refreshProcessingStatus,
  resetRecordingState,
  retryRecordingUpload,
  startTabRecording,
  stopTabRecording,
} from '../recording/recording-client';
import { OrganizationItem, UserResponse } from '../types/auth';
import { DetectedMeeting } from '../types/meeting';
import {
  INITIAL_RECORDING_STATE,
  RecordingStateSnapshot,
} from '../types/recording';

type AuthViewState = 'LOADING' | 'UNAUTHENTICATED' | 'AUTHENTICATED';
type ThemeMode = 'light' | 'dark';

const THEME_STORAGE_KEY = 'standnote_ext_theme';

function formatDuration(ms: number): string {
  const totalSeconds = Math.max(0, Math.floor(ms / 1000));
  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;
  const pad = (n: number) => n.toString().padStart(2, '0');
  return hours > 0
    ? `${pad(hours)}:${pad(minutes)}:${pad(seconds)}`
    : `${pad(minutes)}:${pad(seconds)}`;
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function getInitials(name?: string | null): string {
  if (!name) return 'SN';
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'SN';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function getPipelineProgress(status?: string | null): {
  stageIdx: number;
  percent: number;
  phaseLabel: string;
} {
  switch (status) {
    case 'TRANSCRIBING':
      return { stageIdx: 1, percent: 52, phaseLabel: 'Transcribing' };
    case 'GENERATING_SUMMARY':
    case 'EXTRACTING_INSIGHTS':
      return { stageIdx: 2, percent: 82, phaseLabel: 'Summarising' };
    case 'COMPLETED':
    case 'PARTIALLY_COMPLETED':
      return { stageIdx: 3, percent: 100, phaseLabel: 'Notes ready' };
    default:
      return { stageIdx: 0, percent: 24, phaseLabel: 'Queued in cloud' };
  }
}

export const App: React.FC = () => {
  const [theme, setTheme] = useState<ThemeMode>(() => {
    try {
      return localStorage.getItem(THEME_STORAGE_KEY) === 'dark' ? 'dark' : 'light';
    } catch {
      return 'light';
    }
  });

  const [viewState, setViewState] = useState<AuthViewState>('LOADING');
  const [user, setUser] = useState<UserResponse | null>(null);
  const [organizations, setOrganizations] = useState<OrganizationItem[]>([]);
  const [activeOrgId, setActiveOrgId] = useState<string>('');

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [requiresEmailVerification, setRequiresEmailVerification] = useState(false);

  const [detectedMeeting, setDetectedMeeting] = useState<DetectedMeeting | null>(null);
  const [meetingTitle, setMeetingTitle] = useState('');
  const [includeMic, setIncludeMic] = useState(true);
  const [isDetecting, setIsDetecting] = useState(false);

  const [recordingState, setRecordingState] = useState<RecordingStateSnapshot>(
    INITIAL_RECORDING_STATE
  );
  const [elapsedMs, setElapsedMs] = useState(0);
  const [isRecordingActionPending, setIsRecordingActionPending] = useState(false);

  const waveDelays = useMemo(
    () =>
      Array.from({ length: 28 }, (_, i) => ({
        delay: `${-((i * 0.13) % 1).toFixed(2)}s`,
        duration: `${(0.65 + ((i * 7) % 5) * 0.14).toFixed(2)}s`,
      })),
    []
  );

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    try {
      localStorage.setItem(THEME_STORAGE_KEY, theme);
    } catch {
      // ignore storage errors
    }
  }, [theme]);

  const toggleTheme = () => {
    setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'));
  };

  const runMeetingDetection = useCallback(async () => {
    setIsDetecting(true);
    try {
      const result = await detectActiveTabMeeting();
      setDetectedMeeting(result);
      if (result.isSupported) {
        setMeetingTitle(result.title);
      }
    } finally {
      setIsDetecting(false);
    }
  }, []);

  const syncRecordingState = useCallback(async () => {
    try {
      const state = await getRecordingState();
      setRecordingState(state);
      if (state.status === 'RECORDING' && state.startedAt) {
        setElapsedMs(Date.now() - state.startedAt);
      }
    } catch {
      // Service worker may not be awake yet; keep default IDLE
    }
  }, []);

  useEffect(() => {
    if (recordingState.status !== 'RECORDING' || !recordingState.startedAt) {
      return;
    }
    const startedAt = recordingState.startedAt;
    setElapsedMs(Date.now() - startedAt);
    const interval = window.setInterval(() => {
      setElapsedMs(Date.now() - startedAt);
    }, 500);
    return () => window.clearInterval(interval);
  }, [recordingState.status, recordingState.startedAt]);

  useEffect(() => {
    if (recordingState.status !== 'UPLOADING' && recordingState.status !== 'STOPPING') {
      return;
    }
    const interval = window.setInterval(() => {
      void syncRecordingState();
    }, 1500);
    return () => window.clearInterval(interval);
  }, [recordingState.status, syncRecordingState]);

  useEffect(() => {
    if (recordingState.status !== 'PROCESSING') {
      return;
    }
    const poll = () => {
      void refreshProcessingStatus().then((res) => {
        if (res?.state) {
          setRecordingState(res.state);
        }
      });
    };
    poll();
    const interval = window.setInterval(poll, 3000);
    return () => window.clearInterval(interval);
  }, [recordingState.status]);

  useEffect(() => {
    let mounted = true;

    const unsubscribe = onSessionExpired(() => {
      if (!mounted) return;
      setUser(null);
      setOrganizations([]);
      setActiveOrgId('');
      setDetectedMeeting(null);
      setErrorMessage('Your session has expired. Please sign in again.');
      setViewState('UNAUTHENTICATED');
    });

    const bootstrap = async () => {
      try {
        const snapshot = await authService.restoreSession();
        if (!mounted) return;
        if (snapshot) {
          setUser(snapshot.user);
          setOrganizations(snapshot.organizations);
          setActiveOrgId(snapshot.activeOrgId);
          setViewState('AUTHENTICATED');
          void syncRecordingState();
          void runMeetingDetection();
        } else {
          setViewState('UNAUTHENTICATED');
        }
      } catch (err) {
        if (!mounted) return;
        if (err instanceof ApiClientError && err.errorCode === 'EMAIL_NOT_VERIFIED') {
          setRequiresEmailVerification(true);
          setErrorMessage(
            'Please verify your email address on the StandNote website before using the extension.'
          );
        } else {
          const message =
            err instanceof ApiClientError
              ? err.message
              : 'Unable to restore session. Please sign in.';
          setErrorMessage(message);
        }
        setViewState('UNAUTHENTICATED');
      }
    };

    bootstrap();

    return () => {
      mounted = false;
      unsubscribe();
    };
  }, [runMeetingDetection, syncRecordingState]);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isSubmitting) return;

    const trimmedEmail = email.trim();
    if (!trimmedEmail || !password) {
      setErrorMessage('Please enter both your email and password.');
      return;
    }

    setErrorMessage(null);
    setRequiresEmailVerification(false);
    setIsSubmitting(true);
    try {
      const snapshot = await authService.login(trimmedEmail, password);
      setUser(snapshot.user);
      setOrganizations(snapshot.organizations);
      setActiveOrgId(snapshot.activeOrgId);
      setPassword('');
      setViewState('AUTHENTICATED');
      void syncRecordingState();
      void runMeetingDetection();
    } catch (err) {
      if (err instanceof ApiClientError && err.errorCode === 'EMAIL_NOT_VERIFIED') {
        setRequiresEmailVerification(true);
        setErrorMessage(
          'Please verify your email address on the StandNote website before using the extension.'
        );
      } else {
        const message =
          err instanceof ApiClientError
            ? err.message
            : 'Sign in failed. Please check your credentials and try again.';
        setErrorMessage(message);
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleSelectOrg = async (orgId: string) => {
    setActiveOrgId(orgId);
    await authService.selectOrganization(orgId);
  };

  const handleLogout = async () => {
    setIsSubmitting(true);
    await authService.logout();
    setUser(null);
    setOrganizations([]);
    setActiveOrgId('');
    setDetectedMeeting(null);
    setRecordingState(INITIAL_RECORDING_STATE);
    setPassword('');
    setErrorMessage(null);
    setRequiresEmailVerification(false);
    setIsSubmitting(false);
    setViewState('UNAUTHENTICATED');
  };

  const handleStartRecording = async () => {
    if (!detectedMeeting?.isSupported || !detectedMeeting.platform || isRecordingActionPending) {
      return;
    }
    setIsRecordingActionPending(true);
    try {
      const response = await startTabRecording({
        meetingTitle: meetingTitle.trim() || detectedMeeting.title,
        meetingUrl: detectedMeeting.url,
        meetingCode: detectedMeeting.meetingCode,
        platform: detectedMeeting.platform,
        organizationId: activeOrgId,
        includeMic,
      });
      setRecordingState(response.state);
    } catch (err) {
      setRecordingState({
        ...INITIAL_RECORDING_STATE,
        status: 'FAILED',
        errorMessage:
          err instanceof Error ? err.message : 'Unable to start recording.',
      });
    } finally {
      setIsRecordingActionPending(false);
    }
  };

  const handleStopRecording = async () => {
    if (isRecordingActionPending) return;
    setIsRecordingActionPending(true);
    try {
      const response = await stopTabRecording();
      setRecordingState(response.state);
    } finally {
      setIsRecordingActionPending(false);
    }
  };

  const handleResetRecording = async () => {
    const response = await resetRecordingState();
    setRecordingState(response.state);
  };

  const handleRetryUpload = async () => {
    if (isRecordingActionPending) return;
    setIsRecordingActionPending(true);
    try {
      const response = await retryRecordingUpload();
      setRecordingState(response.state);
    } finally {
      setIsRecordingActionPending(false);
    }
  };

  const openWebUrl = (path = '') => {
    window.open(`${WEB_APP_URL}${path}`, '_blank', 'noopener,noreferrer');
  };

  const activeOrg = organizations.find((o) => o.id === activeOrgId);
  const isActivelyRecording =
    recordingState.status === 'RECORDING' ||
    recordingState.status === 'INITIALIZING' ||
    recordingState.status === 'STOPPING';

  const pipeline = getPipelineProgress(recordingState.pipelineStatus);
  const pipelineSteps = [
    { title: 'Audio verified & stored', sub: 'Encrypted upload complete' },
    { title: 'Transcribing conversation', sub: 'Speaker labels & timestamps' },
    { title: 'Extracting notes & actions', sub: 'Summary, owners, decisions' },
  ];

  const isDoneView = recordingState.status === 'COMPLETED';

  return (
    <main className={`pop ${isDoneView ? 'done' : ''}`}>
      {/* Header Bar */}
      <header className="bar">
        <div className="logo">
          <Radio className="h-5 w-5 text-white" />
        </div>
        <div className="brand">
          StandNote <em className="ai">AI</em>
          <small>Meeting Intelligence</small>
        </div>
        <div className="flex-1" />
        <button
          type="button"
          onClick={toggleTheme}
          aria-label="Toggle theme"
          title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
          className="btn !p-0"
        >
          {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
        </button>

        {viewState === 'AUTHENTICATED' && (
          <>
            <button
              type="button"
              onClick={() => openWebUrl('/app')}
              aria-label="Open Dashboard"
              title="Open StandNote Dashboard"
              className="btn !p-0"
            >
              <LayoutDashboard className="h-4 w-4" />
            </button>
            {!isActivelyRecording && (
              <button
                type="button"
                onClick={handleLogout}
                disabled={isSubmitting}
                title="Sign out"
                className="btn"
              >
                <LogOut className="h-3.5 w-3.5" />
                <span>Sign out</span>
              </button>
            )}
          </>
        )}
      </header>

      {/* Main Content */}
      <div className="my-3 flex flex-1 flex-col justify-center">
        {/* 1. LOADING / RESTORING SESSION */}
        {viewState === 'LOADING' && (
          <div className="scr space-y-3">
            <section className="clay p-5 text-center">
              <div className="shield">
                <div className="ring" />
                <ShieldCheck className="h-8 w-8 text-white" />
              </div>
              <h2
                className="mt-4 text-lg font-extrabold"
                style={{ fontFamily: 'var(--fh)' }}
              >
                Restoring secure session
              </h2>
              <p className="mt-1 text-xs" style={{ color: 'var(--mut)' }}>
                Verifying your encrypted credentials and syncing workspace...
              </p>
              <div className="track mt-4">
                <div className="fill" style={{ width: '68%' }} />
              </div>
            </section>
            <p className="note-row px-1">
              <Lock className="mt-0.5 h-3.5 w-3.5 shrink-0" />
              <span>Your session tokens stay isolated inside trusted extension storage.</span>
            </p>
          </div>
        )}

        {/* 2. UNAUTHENTICATED / SIGN IN */}
        {viewState === 'UNAUTHENTICATED' && (
          <div className="scr">
            <section className="clay p-5">
              <span
                className="inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-bold"
                style={{ background: 'rgba(0, 132, 255, 0.12)', color: 'var(--pri)' }}
              >
                <Sparkles className="h-3 w-3" />
                <span>AI Meeting Capture</span>
              </span>

              <h2
                className="mt-3 text-xl font-extrabold tracking-tight"
                style={{ fontFamily: 'var(--fh)' }}
              >
                Sign in to StandNote
              </h2>
              <p className="mt-1 text-xs leading-relaxed" style={{ color: 'var(--mut)' }}>
                Capture Google Meet audio cleanly and turn calls into structured notes and action items.
              </p>

              {errorMessage && (
                <div
                  className="mt-3.5 space-y-2 rounded-2xl border p-3 text-xs"
                  style={{
                    borderColor: 'rgba(239, 68, 68, 0.35)',
                    background: 'rgba(239, 68, 68, 0.08)',
                    color: '#dc2626',
                  }}
                >
                  <div className="flex items-start gap-2">
                    <AlertCircle className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                    <span className="font-semibold leading-snug">{errorMessage}</span>
                  </div>
                  {requiresEmailVerification && (
                    <button
                      type="button"
                      onClick={() =>
                        openWebUrl(
                          `/verify-email${
                            email.trim() ? `?email=${encodeURIComponent(email.trim())}` : ''
                          }`
                        )
                      }
                      className="cta !h-9 !text-xs"
                    >
                      <span>Verify Email on StandNote Web</span>
                      <ExternalLink className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>
              )}

              <form onSubmit={handleLogin} className="mt-4 space-y-3" noValidate>
                <div>
                  <label htmlFor="email" className="mb-1.5 block text-xs font-bold">
                    Work Email
                  </label>
                  <div className="fld">
                    <Mail className="h-4 w-4 shrink-0" />
                    <input
                      id="email"
                      type="email"
                      autoComplete="email"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      placeholder="you@company.com"
                    />
                  </div>
                </div>

                <div>
                  <label htmlFor="password" className="mb-1.5 block text-xs font-bold">
                    Password
                  </label>
                  <div className="fld">
                    <Lock className="h-4 w-4 shrink-0" />
                    <input
                      id="password"
                      type={showPassword ? 'text' : 'password'}
                      autoComplete="current-password"
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      placeholder="••••••••"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword((prev) => !prev)}
                      aria-label={showPassword ? 'Hide password' : 'Show password'}
                      className="cursor-pointer border-0 bg-transparent p-1 text-current hover:opacity-80"
                    >
                      {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                    </button>
                  </div>
                </div>

                <button type="submit" disabled={isSubmitting} className="cta mt-2">
                  {isSubmitting ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      <span>Signing in...</span>
                    </>
                  ) : (
                    <>
                      <span>Sign In</span>
                      <ChevronRight className="h-4 w-4" />
                    </>
                  )}
                </button>
              </form>

              <button
                type="button"
                onClick={() => openWebUrl('/register')}
                className="mt-4 flex w-full cursor-pointer items-center justify-center gap-1.5 border-t pt-3.5 text-xs font-bold"
                style={{ borderColor: 'var(--bd)', color: 'var(--pri)' }}
              >
                <span>New to StandNote? Create an account</span>
                <ExternalLink className="h-3.5 w-3.5" />
              </button>
            </section>
          </div>
        )}

        {/* 3. AUTHENTICATED VIEWS */}
        {viewState === 'AUTHENTICATED' && user && (
          <div className="scr space-y-3">
            {/* A. ACTIVE RECORDING */}
            {isActivelyRecording && (
              <>
                <section className="clay p-4">
                  <div className="flex items-center justify-between">
                    <div className="st-pill">
                      <span className="dot dot-live" />
                      <span>
                        {recordingState.status === 'INITIALIZING'
                          ? 'Initializing'
                          : recordingState.status === 'STOPPING'
                            ? 'Finalizing'
                            : 'Live capture'}
                      </span>
                    </div>
                    <span
                      className="font-mono text-lg font-extrabold tabular-nums"
                      style={{ fontFamily: 'var(--fh)' }}
                    >
                      {formatDuration(elapsedMs)}
                    </span>
                  </div>

                  <h2
                    className="mt-2 truncate text-lg font-extrabold"
                    style={{ fontFamily: 'var(--fh)' }}
                  >
                    {recordingState.meetingTitle}
                  </h2>

                  <div className="mt-2.5 flex flex-wrap gap-2">
                    <span className="chip">Tab Audio</span>
                    <span className={`chip ${recordingState.micActive ? 'chip-ok' : ''}`}>
                      {recordingState.micActive ? 'Mic Active' : 'Mic Muted'}
                    </span>
                  </div>

                  <div className="wave wave-live" aria-hidden="true">
                    {waveDelays.map((bar, idx) => (
                      <i
                        key={idx}
                        style={{
                          animationDelay: bar.delay,
                          animationDuration: bar.duration,
                        }}
                      />
                    ))}
                  </div>
                </section>

                {recordingState.warningMessage && (
                  <div
                    className="clay flex items-start gap-2 p-3 text-xs"
                    style={{ color: 'var(--warn)' }}
                  >
                    <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                    <span className="font-semibold">{recordingState.warningMessage}</span>
                  </div>
                )}

                <p className="note-row px-1">
                  <Cloud className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                  <span>Recording continues safely in the background if you close this popup.</span>
                </p>

                <button
                  type="button"
                  onClick={handleStopRecording}
                  disabled={isRecordingActionPending || recordingState.status === 'STOPPING'}
                  className="cta cta-danger"
                >
                  <Square className="h-3.5 w-3.5 fill-current" />
                  <span>Stop & Save Recording</span>
                </button>
              </>
            )}

            {/* B. UPLOADING */}
            {recordingState.status === 'UPLOADING' && (
              <>
                <section className="clay p-4">
                  <div className="st-pill">
                    <span className="dot" />
                    <span>Uploading audio</span>
                  </div>
                  <h2
                    className="mt-2 truncate text-lg font-extrabold"
                    style={{ fontFamily: 'var(--fh)' }}
                  >
                    {recordingState.meetingTitle}
                  </h2>
                  <div className="mt-2.5 flex flex-wrap gap-2">
                    <span className="chip">Encrypted Transfer</span>
                    {recordingState.lastSummary && (
                      <span className="chip">
                        {formatBytes(recordingState.lastSummary.byteLength)}
                      </span>
                    )}
                  </div>
                </section>

                <section className="clay p-4">
                  <div className="mb-2.5 flex items-baseline justify-between">
                    <span className="text-xs font-extrabold">Uploading to StandNote</span>
                    <span
                      className="text-xs font-bold"
                      style={{ color: 'var(--pri)' }}
                    >
                      In progress
                    </span>
                  </div>
                  <div className="track">
                    <div className="fill" style={{ width: '64%' }} />
                  </div>
                </section>
              </>
            )}

            {/* C. PROCESSING IN CLOUD */}
            {recordingState.status === 'PROCESSING' && (
              <>
                <section className="clay p-4">
                  <div className="st-pill">
                    <span className="dot" />
                    <span>Processing in cloud</span>
                  </div>
                  <h2
                    className="mt-2 truncate text-lg font-extrabold"
                    style={{ fontFamily: 'var(--fh)' }}
                  >
                    {recordingState.meetingTitle}
                  </h2>
                  <div className="mt-2 flex flex-wrap gap-2">
                    <span className="chip">Google Meet</span>
                    {recordingState.lastSummary && (
                      <span className="chip">
                        {formatDuration(recordingState.lastSummary.durationMs)}
                      </span>
                    )}
                  </div>
                  <div className="wave" aria-hidden="true">
                    {waveDelays.map((bar, idx) => (
                      <i
                        key={idx}
                        style={{
                          animationDelay: bar.delay,
                          animationDuration: bar.duration,
                        }}
                      />
                    ))}
                  </div>
                </section>

                <section className="clay p-4">
                  <div className="mb-2.5 flex items-baseline justify-between">
                    <span className="text-sm font-extrabold">{pipeline.phaseLabel}</span>
                    <b
                      className="text-2xl font-extrabold"
                      style={{ fontFamily: 'var(--fh)', color: 'var(--pri)' }}
                    >
                      {pipeline.percent}
                      <small className="text-sm">%</small>
                    </b>
                  </div>
                  <div className="track">
                    <div className="fill" style={{ width: `${pipeline.percent}%` }} />
                  </div>
                  <div
                    className="mt-2.5 flex justify-between text-[10.5px] font-extrabold"
                    style={{ color: 'var(--mut)' }}
                  >
                    {['Upload', 'Transcribe', 'Summarise', 'Ready'].map((lbl, idx) => (
                      <span
                        key={lbl}
                        style={{ color: idx <= pipeline.stageIdx ? 'var(--pri)' : undefined }}
                      >
                        {lbl}
                      </span>
                    ))}
                  </div>
                </section>

                <section className="clay px-4 py-2">
                  {pipelineSteps.map((step, idx) => {
                    const isDone = idx < pipeline.stageIdx;
                    const isCurrent = idx === pipeline.stageIdx;
                    return (
                      <div key={step.title} className="flex items-center gap-3 py-2.5">
                        <div
                          className={`step-ic ${
                            isDone ? 'step-ic-ok' : isCurrent ? 'step-ic-on' : ''
                          }`}
                        >
                          {isDone ? <Check className="h-3.5 w-3.5 stroke-[3]" /> : idx + 1}
                        </div>
                        <div className="min-w-0 flex-1">
                          <div
                            className="text-xs font-extrabold"
                            style={{ color: isDone || isCurrent ? 'var(--ink)' : 'var(--mut)' }}
                          >
                            {step.title}
                          </div>
                          <div className="text-[11px] font-medium" style={{ color: 'var(--mut)' }}>
                            {step.sub}
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </section>

                <p className="note-row px-1">
                  <Cloud className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                  <span>Safe to close. Processing continues in the cloud.</span>
                </p>

                {recordingState.meetingId && (
                  <button
                    type="button"
                    onClick={() => openWebUrl(`/app/meetings/${recordingState.meetingId}`)}
                    className="cta"
                  >
                    <span>Open meeting</span>
                    <ExternalLink className="h-4 w-4" />
                  </button>
                )}
              </>
            )}

            {/* D. COMPLETED */}
            {recordingState.status === 'COMPLETED' && recordingState.lastSummary && (
              <>
                <section className="clay p-4">
                  <div className="st-pill">
                    <span className="dot" />
                    <span>
                      {recordingState.pipelineStatus === 'COMPLETED' ||
                      recordingState.pipelineStatus === 'PARTIALLY_COMPLETED'
                        ? 'Ready to review'
                        : 'Recording uploaded'}
                    </span>
                  </div>
                  <h2
                    className="mt-2 truncate text-lg font-extrabold"
                    style={{ fontFamily: 'var(--fh)' }}
                  >
                    {recordingState.meetingTitle}
                  </h2>
                  <div className="track mt-3">
                    <div className="fill" style={{ width: '100%' }} />
                  </div>
                </section>

                <div className="grid grid-cols-3 gap-2.5">
                  <div className="res-tile">
                    <b
                      className="block text-base font-extrabold tabular-nums"
                      style={{ fontFamily: 'var(--fh)', color: 'var(--pri)' }}
                    >
                      {formatDuration(recordingState.lastSummary.durationMs)}
                    </b>
                    <span className="text-[10.5px] font-bold" style={{ color: 'var(--mut)' }}>
                      Duration
                    </span>
                  </div>
                  <div className="res-tile">
                    <b
                      className="block text-base font-extrabold tabular-nums"
                      style={{ fontFamily: 'var(--fh)', color: 'var(--pri)' }}
                    >
                      {formatBytes(recordingState.lastSummary.byteLength)}
                    </b>
                    <span className="text-[10.5px] font-bold" style={{ color: 'var(--mut)' }}>
                      Audio size
                    </span>
                  </div>
                  <div className="res-tile">
                    <b
                      className="block text-base font-extrabold"
                      style={{ fontFamily: 'var(--fh)', color: 'var(--ok)' }}
                    >
                      {recordingState.backendStatus === 'UPLOADED' ? 'Synced' : 'Saved'}
                    </b>
                    <span className="text-[10.5px] font-bold" style={{ color: 'var(--mut)' }}>
                      Cloud status
                    </span>
                  </div>
                </div>

                {recordingState.warningMessage && (
                  <p className="px-1 text-xs font-semibold" style={{ color: 'var(--warn)' }}>
                    {recordingState.warningMessage}
                  </p>
                )}

                <div className="flex gap-2.5 pt-1">
                  {recordingState.meetingId && (
                    <button
                      type="button"
                      onClick={() => openWebUrl(`/app/meetings/${recordingState.meetingId}`)}
                      className="cta flex-1"
                    >
                      <span>
                        {recordingState.pipelineStatus === 'COMPLETED' ||
                        recordingState.pipelineStatus === 'PARTIALLY_COMPLETED'
                          ? 'Review notes'
                          : 'Open meeting'}
                      </span>
                      <ExternalLink className="h-4 w-4" />
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={handleResetRecording}
                    className="btn !h-[46px] px-4"
                  >
                    Done
                  </button>
                </div>
              </>
            )}

            {/* E. FAILED */}
            {recordingState.status === 'FAILED' && (
              <section className="clay p-4">
                <div className="flex items-start gap-2.5" style={{ color: '#dc2626' }}>
                  <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" />
                  <div>
                    <h2
                      className="text-base font-extrabold"
                      style={{ fontFamily: 'var(--fh)', color: 'var(--ink)' }}
                    >
                      Recording error
                    </h2>
                    <p className="mt-1 text-xs font-medium">
                      {recordingState.errorMessage || 'Recording could not be completed.'}
                    </p>
                    {recordingState.hasLocalAudio && (
                      <p className="mt-1.5 text-[11px]" style={{ color: 'var(--mut)' }}>
                        Audio chunks are safely preserved locally in IndexedDB for retry.
                      </p>
                    )}
                  </div>
                </div>

                <div className="mt-4 flex gap-2.5">
                  {recordingState.hasLocalAudio && recordingState.recordingId && (
                    <button
                      type="button"
                      onClick={handleRetryUpload}
                      disabled={isRecordingActionPending}
                      className="cta flex-1"
                    >
                      Retry upload
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => openWebUrl('/settings/billing')}
                    className="btn !h-[46px] flex-1"
                  >
                    Open Billing
                  </button>
                  <button
                    type="button"
                    onClick={handleResetRecording}
                    className="btn !h-[46px]"
                  >
                    Dismiss
                  </button>
                </div>
              </section>
            )}

            {/* F. IDLE: USER + ORG + MEETING DETECTION */}
            {recordingState.status === 'IDLE' && (
              <>
                <section className="clay p-4">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex min-w-0 items-center gap-2.5">
                      <div
                        className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-xs font-extrabold"
                        style={{ background: 'rgba(0, 132, 255, 0.12)', color: 'var(--pri)' }}
                      >
                        {getInitials(user.fullName)}
                      </div>
                      <div className="min-w-0">
                        <p className="truncate text-xs font-bold">{user.fullName}</p>
                        <p className="truncate text-[11px]" style={{ color: 'var(--mut)' }}>
                          {user.email}
                        </p>
                      </div>
                    </div>
                    <span className="chip chip-ok shrink-0">Active</span>
                  </div>

                  <div className="mt-3 border-t pt-3" style={{ borderColor: 'var(--bd)' }}>
                    <label
                      htmlFor="org-select"
                      className="mb-1.5 flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider"
                      style={{ color: 'var(--mut)' }}
                    >
                      <Building2 className="h-3.5 w-3.5" style={{ color: 'var(--pri)' }} />
                      <span>Workspace</span>
                    </label>

                    {organizations.length > 0 ? (
                      <div className="fld">
                        <select
                          id="org-select"
                          value={activeOrgId}
                          onChange={(e) => handleSelectOrg(e.target.value)}
                          className="cursor-pointer"
                        >
                          {organizations.map((org) => (
                            <option
                              key={org.id}
                              value={org.id}
                              style={{ background: 'var(--card)', color: 'var(--ink)' }}
                            >
                              {org.name} ({org.role})
                            </option>
                          ))}
                        </select>
                      </div>
                    ) : (
                      <p className="chip">No workspaces found. Create one on StandNote Web.</p>
                    )}
                  </div>
                </section>

                {detectedMeeting?.isSupported ? (
                  <section className="clay p-4">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2.5">
                        <div
                          className="flex h-9 w-9 items-center justify-center rounded-xl"
                          style={{ background: 'rgba(0, 132, 255, 0.12)', color: 'var(--pri)' }}
                        >
                          <Video className="h-4 w-4" />
                        </div>
                        <div>
                          <div className="flex items-center gap-1.5">
                            <p className="text-xs font-extrabold">{detectedMeeting.platformLabel}</p>
                            {detectedMeeting.inCallUiDetected && (
                              <span className="chip chip-ok !px-2 !py-0.5 !text-[10px]">
                                In Call
                              </span>
                            )}
                          </div>
                          <p className="font-mono text-[10.5px]" style={{ color: 'var(--mut)' }}>
                            {detectedMeeting.meetingCode}
                          </p>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={runMeetingDetection}
                        disabled={isDetecting}
                        title="Refresh detection"
                        className="btn !h-8 !min-w-8 !p-0"
                      >
                        <RefreshCw className={`h-3.5 w-3.5 ${isDetecting ? 'animate-spin' : ''}`} />
                      </button>
                    </div>

                    <div className="mt-3">
                      <label htmlFor="meeting-title" className="mb-1.5 block text-xs font-bold">
                        Meeting Title
                      </label>
                      <div className="fld">
                        <input
                          id="meeting-title"
                          type="text"
                          value={meetingTitle}
                          onChange={(e) => setMeetingTitle(e.target.value)}
                          placeholder="e.g. Weekly product sync"
                        />
                      </div>
                    </div>

                    <div
                      className="mt-3 flex items-center justify-between rounded-2xl px-3.5 py-2.5"
                      style={{ background: 'var(--rec)', boxShadow: 'var(--recess)' }}
                    >
                      <div className="flex items-center gap-2">
                        {includeMic ? (
                          <Mic className="h-4 w-4" style={{ color: 'var(--pri)' }} />
                        ) : (
                          <MicOff className="h-4 w-4" style={{ color: 'var(--mut)' }} />
                        )}
                        <div>
                          <span className="block text-xs font-bold">Include microphone</span>
                          <span className="block text-[10.5px]" style={{ color: 'var(--mut)' }}>
                            {includeMic ? 'Tab audio + your voice' : 'Tab audio only'}
                          </span>
                        </div>
                      </div>
                      <button
                        type="button"
                        role="switch"
                        aria-checked={includeMic}
                        onClick={() => setIncludeMic((prev) => !prev)}
                        className={`relative inline-flex h-6 w-10 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors ${
                          includeMic ? 'bg-[#0084FF]' : 'bg-slate-300'
                        }`}
                      >
                        <span
                          className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition ${
                            includeMic ? 'translate-x-4' : 'translate-x-0'
                          }`}
                        />
                      </button>
                    </div>

                    <p className="note-row mt-3 px-0.5">
                      <ShieldCheck
                        className="mt-0.5 h-3.5 w-3.5 shrink-0"
                        style={{ color: 'var(--pri)' }}
                      />
                      <span>
                        Saves to <strong>{activeOrg?.name ?? 'your workspace'}</strong>. Notify participants before recording.
                      </span>
                    </p>

                    <button
                      type="button"
                      onClick={handleStartRecording}
                      disabled={isRecordingActionPending || !activeOrgId}
                      className="cta mt-3"
                    >
                      {isRecordingActionPending ? (
                        <>
                          <Loader2 className="h-4 w-4 animate-spin" />
                          <span>Starting capture...</span>
                        </>
                      ) : (
                        <>
                          <span className="h-2.5 w-2.5 rounded-full bg-white" />
                          <span>Start Recording</span>
                        </>
                      )}
                    </button>
                  </section>
                ) : (
                  <section className="clay p-5 text-center">
                    <div
                      className="mx-auto flex h-11 w-11 items-center justify-center rounded-2xl"
                      style={{ background: 'rgba(0, 132, 255, 0.12)', color: 'var(--pri)' }}
                    >
                      <Video className="h-5 w-5" />
                    </div>
                    <h3
                      className="mt-3 text-sm font-extrabold"
                      style={{ fontFamily: 'var(--fh)' }}
                    >
                      No Active Meeting Detected
                    </h3>
                    <p className="mt-1 text-xs leading-relaxed" style={{ color: 'var(--mut)' }}>
                      Open a Google Meet call tab to start capturing audio and generating AI notes.
                    </p>
                    <div className="mt-4 flex gap-2.5">
                      <button
                        type="button"
                        onClick={runMeetingDetection}
                        disabled={isDetecting}
                        className="btn !h-10 flex-1"
                      >
                        <RefreshCw className={`h-3.5 w-3.5 ${isDetecting ? 'animate-spin' : ''}`} />
                        <span>Refresh</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => openWebUrl('/app')}
                        className="cta !h-10 flex-1 !text-xs"
                      >
                        <span>Dashboard</span>
                        <ExternalLink className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </section>
                )}
              </>
            )}
          </div>
        )}
      </div>

      {/* Footer */}
      <footer
        className="flex items-center justify-between pt-2 text-[11px] font-bold"
        style={{ color: 'var(--mut)' }}
      >
        <span>StandNote Chrome Extension</span>
        <span>v0.1.0</span>
      </footer>
    </main>
  );
};

export default App;
