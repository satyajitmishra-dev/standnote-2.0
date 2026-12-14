import React, { useCallback, useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, Loader2, RotateCcw } from 'lucide-react';
import {
  MeetingProcessingStatus,
  MeetingProcessingStatusResponse,
  processingApi,
} from '../../../lib/api/processing-api';

const ACTIVE_STATUSES = new Set<MeetingProcessingStatus>([
  'AWAITING_AUDIO',
  'QUEUED',
  'TRANSCRIBING',
  'GENERATING_SUMMARY',
  'EXTRACTING_INSIGHTS',
]);

function getStageDescription(status: MeetingProcessingStatus): string {
  switch (status) {
    case 'AWAITING_AUDIO':
      return 'Waiting for meeting audio upload to complete.';
    case 'QUEUED':
      return 'Your recording is waiting to be processed.';
    case 'TRANSCRIBING':
      return 'Transcribing meeting audio...';
    case 'GENERATING_SUMMARY':
      return 'Your meeting audio was uploaded successfully. Your notes are being prepared.';
    case 'EXTRACTING_INSIGHTS':
      return 'Extracting action items, decisions, and open questions...';
    case 'COMPLETED':
      return 'AI meeting notes, decisions, and action items are ready.';
    case 'PARTIALLY_COMPLETED':
      return 'Some parts of this meeting could not be processed. The available notes are ready.';
    case 'FAILED':
      return "We couldn't generate your meeting notes. Your recording is still available, and you can try again.";
    default:
      return '';
  }
}

interface Props {
  meetingId: string;
  onCompleted?: () => void;
}

export const MeetingProcessingBanner: React.FC<Props> = ({ meetingId, onCompleted }) => {
  const [statusData, setStatusData] = useState<MeetingProcessingStatusResponse | null>(null);
  const [isRetrying, setIsRetrying] = useState(false);

  const loadStatus = useCallback(
    async (signal?: AbortSignal) => {
      try {
        const res = await processingApi.getStatus(meetingId, signal);
        setStatusData((prev) => {
          if (
            prev &&
            ACTIVE_STATUSES.has(prev.status) &&
            (res.status === 'COMPLETED' || res.status === 'PARTIALLY_COMPLETED')
          ) {
            onCompleted?.();
          }
          return res;
        });
      } catch {
        // Ignore aborted or transient errors
      }
    },
    [meetingId, onCompleted]
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadStatus(controller.signal);

    return () => {
      controller.abort();
    };
  }, [loadStatus]);

  useEffect(() => {
    if (!statusData || !ACTIVE_STATUSES.has(statusData.status)) {
      return;
    }

    const controller = new AbortController();
    const startedAt = Date.now();
    let timerId: number | undefined;
    let cancelled = false;

    const scheduleNext = () => {
      if (cancelled) return;
      const elapsedMs = Date.now() - startedAt;
      const delayMs = elapsedMs < 30_000 ? 2000 : 4000;
      timerId = window.setTimeout(async () => {
        await loadStatus(controller.signal);
        scheduleNext();
      }, delayMs);
    };

    scheduleNext();

    return () => {
      cancelled = true;
      controller.abort();
      if (timerId !== undefined) {
        window.clearTimeout(timerId);
      }
    };
  }, [statusData?.status, loadStatus]);

  if (!statusData || statusData.status === 'NOT_STARTED') {
    return null;
  }

  const isActive = ACTIVE_STATUSES.has(statusData.status);
  const isFailed = statusData.status === 'FAILED' || statusData.status === 'PARTIALLY_COMPLETED';

  const handleRetry = async () => {
    if (isRetrying) return;
    setIsRetrying(true);
    try {
      const updated = await processingApi.retry(meetingId);
      setStatusData(updated);
    } finally {
      setIsRetrying(false);
    }
  };

  return (
    <div
      className={`mb-4 rounded-2xl border px-4 py-3 flex items-center justify-between gap-4 ${
        isFailed
          ? 'border-amber-200 bg-amber-50/80 text-amber-900 dark:border-amber-500/30 dark:bg-amber-950/30 dark:text-amber-200'
          : isActive
            ? 'border-[#0084FF]/25 bg-[#0084FF]/5 text-[#171B2B] dark:text-[#F8FAFC]'
            : 'border-emerald-200 bg-emerald-50/80 text-emerald-900 dark:border-emerald-500/30 dark:bg-emerald-950/30 dark:text-emerald-200'
      }`}
    >
      <div className="flex items-center gap-3">
        {isActive ? (
          <Loader2 className="w-4 h-4 animate-spin text-[#0084FF] shrink-0" />
        ) : isFailed ? (
          <AlertCircle className="w-4 h-4 text-amber-600 shrink-0" />
        ) : (
          <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
        )}
        <div>
          <p className="text-xs font-semibold">
            AI Pipeline: {statusData.status.replace(/_/g, ' ')}
          </p>
          <p className="text-[11px] opacity-85">
            {statusData.lastErrorMessage || getStageDescription(statusData.status)}
          </p>
        </div>
      </div>

      {statusData.retryAvailable && (
        <button
          type="button"
          onClick={handleRetry}
          disabled={isRetrying}
          className="inline-flex items-center gap-1.5 rounded-xl bg-[#0084FF] px-3 py-1.5 text-xs font-medium text-white hover:bg-[#319AFF] disabled:opacity-60 shrink-0"
        >
          <RotateCcw className={`w-3.5 h-3.5 ${isRetrying ? 'animate-spin' : ''}`} />
          <span>Retry</span>
        </button>
      )}
    </div>
  );
};
