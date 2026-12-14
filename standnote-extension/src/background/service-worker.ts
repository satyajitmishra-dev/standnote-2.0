import { ApiClientError } from '../api/http-client';
import { intelligenceApi } from '../api/intelligence-api';
import { meetingApi } from '../api/meeting-api';
import { BackendRecordingStatus, recordingApi } from '../api/recording-api';
import { GoogleMeetAdapter } from '../meeting/google-meet-adapter';
import { recordingDb } from '../storage/recording-db';
import {
  ExtensionMessage,
  OffscreenStartResponse,
  OffscreenStopResponse,
  RecordingStateResponse,
  StartRecordingPayload,
} from '../types/messages';
import {
  INITIAL_RECORDING_STATE,
  RecordingStateSnapshot,
} from '../types/recording';

const RECORDING_STATE_STORAGE_KEY = 'standnote_ext_recording_state';
const OFFSCREEN_DOCUMENT_PATH = 'offscreen.html';
const MULTIPART_THRESHOLD_BYTES = 200 * 1024 * 1024; // >200 MB uses direct-to-R2 multipart

let inFlightStop: Promise<RecordingStateResponse> | null = null;
let inFlightUpload: Promise<RecordingStateResponse> | null = null;
let inFlightProcessingCheck: Promise<RecordingStateResponse> | null = null;

async function setRecordingBadge(active: boolean): Promise<void> {
  try {
    if (active) {
      await chrome.action.setBadgeBackgroundColor({ color: '#DC2626' });
      await chrome.action.setBadgeText({ text: 'REC' });
    } else {
      await chrome.action.setBadgeText({ text: '' });
    }
  } catch {
    // Ignore badge errors if action API is unavailable
  }
}

async function getRecordingState(): Promise<RecordingStateSnapshot> {
  const result = await chrome.storage.local.get(RECORDING_STATE_STORAGE_KEY);
  const stored = result[RECORDING_STATE_STORAGE_KEY] as
    | RecordingStateSnapshot
    | undefined;
  return stored ?? { ...INITIAL_RECORDING_STATE };
}

async function setRecordingState(
  state: RecordingStateSnapshot
): Promise<RecordingStateSnapshot> {
  await chrome.storage.local.set({ [RECORDING_STATE_STORAGE_KEY]: state });
  return state;
}

async function hasOffscreenDocument(): Promise<boolean> {
  const offscreenUrl = chrome.runtime.getURL(OFFSCREEN_DOCUMENT_PATH);
  const contexts = await chrome.runtime.getContexts({
    contextTypes: [chrome.runtime.ContextType.OFFSCREEN_DOCUMENT],
    documentUrls: [offscreenUrl],
  });
  return contexts.length > 0;
}

async function ensureOffscreenDocument(): Promise<void> {
  if (await hasOffscreenDocument()) {
    return;
  }
  await chrome.offscreen.createDocument({
    url: OFFSCREEN_DOCUMENT_PATH,
    reasons: [chrome.offscreen.Reason.USER_MEDIA],
    justification:
      'Capture meeting tab audio and optional microphone audio for StandNote recording.',
  });
}

async function closeOffscreenDocumentIfOpen(): Promise<void> {
  if (await hasOffscreenDocument()) {
    await chrome.offscreen.closeDocument().catch(() => undefined);
  }
}

async function handleStartRecording(
  payload: StartRecordingPayload
): Promise<RecordingStateResponse> {
  const current = await getRecordingState();
  if (
    current.status === 'RECORDING' ||
    current.status === 'INITIALIZING' ||
    current.status === 'STOPPING'
  ) {
    return {
      ok: false,
      state: current,
      error: 'A recording is already in progress.',
    };
  }

  if (!payload.organizationId) {
    const failedState = await setRecordingState({
      ...INITIAL_RECORDING_STATE,
      status: 'FAILED',
      errorMessage: 'Select an organization before starting a recording.',
    });
    return { ok: false, state: failedState, error: failedState.errorMessage ?? undefined };
  }

  let workingState = await setRecordingState({
    ...INITIAL_RECORDING_STATE,
    status: 'INITIALIZING',
    tabId: payload.tabId,
    meetingTitle: payload.meetingTitle,
    meetingUrl: payload.meetingUrl,
    meetingCode: payload.meetingCode,
    organizationId: payload.organizationId,
    includeMic: payload.includeMic,
  });

  let createdRecordingId: string | null = null;

  try {
    const meeting = await meetingApi.create(payload.organizationId, {
      title: payload.meetingTitle,
      meetingUrl: payload.meetingUrl,
      platform: payload.platform,
    });

    const session = await recordingApi.createSession(
      payload.organizationId,
      meeting.id
    );
    createdRecordingId = session.id;

    workingState = await setRecordingState({
      ...workingState,
      meetingId: meeting.id,
      recordingId: session.id,
      backendStatus: session.status,
    });

    await ensureOffscreenDocument();

    const captureResponse = (await chrome.runtime.sendMessage({
      type: 'OFFSCREEN_START_RECORDING',
      payload: {
        streamId: payload.streamId,
        includeMic: payload.includeMic,
        recordingId: session.id,
        meetingId: meeting.id,
        organizationId: payload.organizationId,
        meetingTitle: payload.meetingTitle,
      },
    })) as OffscreenStartResponse;

    if (!captureResponse?.ok) {
      await closeOffscreenDocumentIfOpen();
      if (createdRecordingId) {
        await recordingApi.cancel(createdRecordingId).catch(() => undefined);
      }
      const failedState = await setRecordingState({
        ...workingState,
        status: 'FAILED',
        backendStatus: 'CANCELLED',
        errorMessage: captureResponse?.error ?? 'Unable to start audio capture.',
      });
      await setRecordingBadge(false);
      return { ok: false, state: failedState, error: failedState.errorMessage ?? undefined };
    }

    const startedSession = await recordingApi.start(session.id);

    const activeState = await setRecordingState({
      ...workingState,
      status: 'RECORDING',
      backendStatus: startedSession.status,
      startedAt: Date.now(),
      micActive: Boolean(captureResponse.micActive),
      warningMessage: captureResponse.warningMessage ?? null,
      errorMessage: null,
    });

    await setRecordingBadge(true);
    return { ok: true, state: activeState };
  } catch (err) {
    await closeOffscreenDocumentIfOpen();
    if (createdRecordingId) {
      await recordingApi.cancel(createdRecordingId).catch(() => undefined);
    }
    await setRecordingBadge(false);
    const errorMessage =
      err instanceof ApiClientError
        ? err.message
        : 'Unable to start recording session. Please try again.';
    const failedState = await setRecordingState({
      ...workingState,
      status: 'FAILED',
      errorMessage,
    });
    return { ok: false, state: failedState, error: errorMessage };
  }
}

async function uploadRecording(recordingId: string): Promise<RecordingStateResponse> {
  if (inFlightUpload) {
    return inFlightUpload;
  }

  inFlightUpload = (async () => {
    const current = await getRecordingState();
    const uploadingState = await setRecordingState({
      ...current,
      status: 'UPLOADING',
      errorMessage: null,
    });

    try {
      const assembled = await recordingDb.assembleRecordingBlob(recordingId);
      if (!assembled || assembled.blob.size === 0) {
        const failedState = await setRecordingState({
          ...uploadingState,
          status: 'FAILED',
          hasLocalAudio: false,
          errorMessage: 'No recorded audio was found in local storage.',
        });
        return { ok: false, state: failedState, error: failedState.errorMessage ?? undefined };
      }

      // Ensure backend session is STOPPED before uploading if a previous stop call failed.
      if (
        uploadingState.backendStatus === 'RECORDING' ||
        uploadingState.backendStatus === 'CREATED'
      ) {
        const stopped = await recordingApi.stop(recordingId);
        uploadingState.backendStatus = stopped.status;
      }

      const fileName = `standnote-${recordingId}.webm`;
      const uploadResult =
        assembled.blob.size > MULTIPART_THRESHOLD_BYTES
          ? await recordingApi.uploadAudioMultipart(recordingId, assembled.blob, fileName)
          : await recordingApi.uploadAudio(recordingId, assembled.blob, fileName);

      await recordingDb.updateStatus(recordingId, 'UPLOADED').catch(() => undefined);
      await recordingDb.deleteRecording(recordingId).catch(() => undefined);

      // Backend AudioUploadService automatically enqueues durable TRANSCRIBE_AUDIO job.
      const processingState = await setRecordingState({
        ...uploadingState,
        status: 'PROCESSING',
        backendStatus: uploadResult.status,
        hasLocalAudio: false,
        pipelineStatus: 'QUEUED',
        errorMessage: null,
      });
      return { ok: true, state: processingState };
    } catch (err) {
      const isNetworkError = err instanceof ApiClientError && err.status === 0;
      const isAuthError = err instanceof ApiClientError && err.status === 401;
      const isQuotaError =
        err instanceof ApiClientError &&
        (err.errorCode === 'STORAGE_LIMIT_EXCEEDED' ||
          err.errorCode === 'FILE_SIZE_LIMIT_EXCEEDED' ||
          err.status === 409 ||
          err.status === 413);

      const message = isAuthError
        ? 'Your session has expired. Please sign in again to retry uploading.'
        : isQuotaError
          ? err.message || 'Your current plan has reached its storage limit. Open StandNote to manage storage or upgrade.'
          : isNetworkError
            ? 'Your recording is saved locally. Retry upload when a connection is available.'
            : "We couldn't upload your recording. Your audio is still saved locally.";

      const failedState = await setRecordingState({
        ...uploadingState,
        status: 'FAILED',
        hasLocalAudio: true,
        errorMessage: message,
      });

      return { ok: false, state: failedState, error: message };
    }
  })().finally(() => {
    inFlightUpload = null;
  });

  return inFlightUpload;
}

async function handleRefreshProcessingStatus(): Promise<RecordingStateResponse> {
  if (inFlightProcessingCheck) {
    return inFlightProcessingCheck;
  }

  inFlightProcessingCheck = (async () => {
    const current = await getRecordingState();
    if (current.status !== 'PROCESSING' || !current.meetingId) {
      return { ok: true, state: current };
    }

    try {
      const statusRes = await intelligenceApi.getProcessingStatus(current.meetingId);

      if (statusRes.status === 'FAILED') {
        const failedState = await setRecordingState({
          ...current,
          status: 'FAILED',
          pipelineStatus: 'FAILED',
          errorMessage:
            statusRes.lastErrorMessage ||
            'Your recording was uploaded, but AI processing could not finish.',
        });
        return { ok: false, state: failedState, error: failedState.errorMessage ?? undefined };
      }

      if (statusRes.status === 'COMPLETED' || statusRes.status === 'PARTIALLY_COMPLETED') {
        const completedState = await setRecordingState({
          ...current,
          status: 'COMPLETED',
          pipelineStatus: statusRes.status,
          warningMessage: statusRes.partialReport
            ? 'Some parts of this meeting could not be processed. The available notes are ready.'
            : current.warningMessage,
          errorMessage: null,
        });
        return { ok: true, state: completedState };
      }

      const updated = await setRecordingState({
        ...current,
        pipelineStatus: statusRes.status,
      });
      return { ok: true, state: updated };
    } catch {
      return { ok: true, state: current };
    }
  })().finally(() => {
    inFlightProcessingCheck = null;
  });

  return inFlightProcessingCheck;
}

async function handleStopRecording(autoReason?: string): Promise<RecordingStateResponse> {
  if (inFlightStop) {
    return inFlightStop;
  }

  inFlightStop = (async () => {
    const current = await getRecordingState();
    if (current.status !== 'RECORDING' && current.status !== 'INITIALIZING') {
      return { ok: true, state: current };
    }

    const stoppingState = await setRecordingState({
      ...current,
      status: 'STOPPING',
    });

    try {
      const response = (await chrome.runtime.sendMessage({
        type: 'OFFSCREEN_STOP_RECORDING',
      })) as OffscreenStopResponse;

      await closeOffscreenDocumentIfOpen();
      await setRecordingBadge(false);

      if (!response?.ok || !response.summary) {
        if (stoppingState.recordingId) {
          await recordingApi.stop(stoppingState.recordingId).catch(() => undefined);
        }
        const failedState = await setRecordingState({
          ...stoppingState,
          status: 'FAILED',
          errorMessage: response?.error ?? 'Recording could not be finalized.',
        });
        return { ok: false, state: failedState, error: failedState.errorMessage ?? undefined };
      }

      let backendStatus: BackendRecordingStatus | null = stoppingState.backendStatus;
      let warningMessage = autoReason ?? stoppingState.warningMessage;

      if (stoppingState.recordingId) {
        try {
          const stoppedSession = await recordingApi.stop(stoppingState.recordingId);
          backendStatus = stoppedSession.status;
        } catch {
          warningMessage =
            'Recording stopped locally, but StandNote server could not be updated.';
        }
      }

      const completedState = await setRecordingState({
        ...stoppingState,
        status: response.summary.byteLength > 0 && stoppingState.recordingId
          ? 'UPLOADING'
          : 'COMPLETED',
        backendStatus,
        hasLocalAudio: response.summary.byteLength > 0,
        warningMessage,
        lastSummary: response.summary,
        errorMessage: null,
      });

      if (response.summary.byteLength > 0 && stoppingState.recordingId) {
        return uploadRecording(stoppingState.recordingId);
      }

      return { ok: true, state: completedState };
    } catch {
      await closeOffscreenDocumentIfOpen();
      await setRecordingBadge(false);
      const meta = stoppingState.recordingId
        ? await recordingDb.getMetadata(stoppingState.recordingId).catch(() => null)
        : null;
      const failedState = await setRecordingState({
        ...stoppingState,
        status: 'FAILED',
        hasLocalAudio: Boolean(meta && meta.totalBytes > 0),
        errorMessage: 'Recording stopped unexpectedly before finalization.',
      });
      return { ok: false, state: failedState, error: failedState.errorMessage ?? undefined };
    }
  })().finally(() => {
    inFlightStop = null;
  });

  return inFlightStop;
}

async function handleInterrupted(reason: string): Promise<void> {
  if (inFlightStop) {
    return;
  }
  const current = await getRecordingState();
  await closeOffscreenDocumentIfOpen();
  await setRecordingBadge(false);

  if (current.status === 'RECORDING' || current.status === 'INITIALIZING') {
    if (current.recordingId) {
      await recordingApi.stop(current.recordingId).catch(() => undefined);
    }
    const meta = current.recordingId
      ? await recordingDb.getMetadata(current.recordingId).catch(() => null)
      : null;
    const hasAudio = Boolean(meta && meta.totalBytes > 0);
    await setRecordingState({
      ...current,
      status: hasAudio && current.recordingId ? 'UPLOADING' : 'FAILED',
      hasLocalAudio: hasAudio,
      warningMessage: hasAudio ? reason : current.warningMessage,
      errorMessage: hasAudio ? null : reason,
      lastSummary: hasAudio && meta
        ? {
            byteLength: meta.totalBytes,
            chunkCount: meta.chunkCount,
            mimeType: meta.mimeType,
            durationMs: Math.max(0, Date.now() - (current.startedAt ?? meta.startedAt)),
            completedAt: Date.now(),
          }
        : null,
    });

    if (hasAudio && current.recordingId) {
      void uploadRecording(current.recordingId);
    }
  }
}

async function handleMeetingEnded(
  reason: string,
  senderTabId?: number
): Promise<void> {
  const current = await getRecordingState();
  if (current.status !== 'RECORDING') {
    return;
  }
  if (senderTabId !== undefined && current.tabId !== null && senderTabId !== current.tabId) {
    return;
  }
  await handleStopRecording(reason);
}

chrome.tabs.onRemoved.addListener((tabId) => {
  void getRecordingState().then((current) => {
    if (current.status === 'RECORDING' && current.tabId === tabId) {
      void handleStopRecording('Meeting tab closed; recording finalized.');
    }
  });
});

chrome.tabs.onUpdated.addListener((tabId, changeInfo) => {
  if (!changeInfo.url) return;
  const newUrl = changeInfo.url;
  void getRecordingState().then((current) => {
    if (current.status !== 'RECORDING' || current.tabId !== tabId) {
      return;
    }
    const nextCode = GoogleMeetAdapter.extractMeetingCode(newUrl);
    if (!nextCode || (current.meetingCode && nextCode !== current.meetingCode)) {
      void handleStopRecording('Navigated away from meeting; recording finalized.');
    }
  });
});

chrome.runtime.onStartup.addListener(() => {
  void recordingDb.cleanupExpiredRecordings().catch(() => undefined);
});

chrome.runtime.onInstalled.addListener(() => {
  void recordingDb.cleanupExpiredRecordings().catch(() => undefined);
});

chrome.runtime.onMessage.addListener(
  (
    message: ExtensionMessage,
    sender: chrome.runtime.MessageSender,
    sendResponse: (response: RecordingStateResponse) => void
  ) => {
    if (sender.id !== chrome.runtime.id) {
      return false;
    }

    if (message.type === 'GET_RECORDING_STATE') {
      void getRecordingState().then((state) => sendResponse({ ok: true, state }));
      return true;
    }

    if (message.type === 'START_RECORDING') {
      void handleStartRecording(message.payload).then(sendResponse);
      return true;
    }

    if (message.type === 'STOP_RECORDING') {
      void handleStopRecording().then(sendResponse);
      return true;
    }

    if (message.type === 'RETRY_UPLOAD') {
      void getRecordingState().then((current) => {
        if (!current.recordingId) {
          sendResponse({
            ok: false,
            state: current,
            error: 'No recording session found to retry.',
          });
          return;
        }
        void uploadRecording(current.recordingId).then(sendResponse);
      });
      return true;
    }

    if (message.type === 'REFRESH_PROCESSING_STATUS') {
      void handleRefreshProcessingStatus().then(sendResponse);
      return true;
    }

    if (message.type === 'RESET_RECORDING_STATE') {
      void setRecordingBadge(false);
      void setRecordingState({ ...INITIAL_RECORDING_STATE }).then((state) =>
        sendResponse({ ok: true, state })
      );
      return true;
    }

    if (message.type === 'OFFSCREEN_RECORDING_INTERRUPTED') {
      void handleInterrupted(message.payload.reason);
      return false;
    }

    if (message.type === 'MEETING_ENDED') {
      void handleMeetingEnded(message.payload.reason, sender.tab?.id);
      return false;
    }

    return false;
  }
);
