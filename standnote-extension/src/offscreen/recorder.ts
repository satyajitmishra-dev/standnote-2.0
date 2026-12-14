import { recordingDb, StorageQuotaError } from '../storage/recording-db';
import {
  ExtensionMessage,
  OffscreenStartResponse,
  OffscreenStopResponse,
} from '../types/messages';
import { LocalRecordingSummary } from '../types/recording';

interface ActiveRecorderSession {
  recordingId: string;
  mediaRecorder: MediaRecorder;
  audioContext: AudioContext;
  tabStream: MediaStream;
  micStream: MediaStream | null;
  mimeType: string;
  startedAt: number;
  nextSequence: number;
  writeQueue: Promise<void>;
  storageFailed: boolean;
}

let activeSession: ActiveRecorderSession | null = null;

function selectSupportedMimeType(): string {
  const candidates = [
    'audio/webm;codecs=opus',
    'audio/webm',
    'audio/ogg;codecs=opus',
  ];
  for (const candidate of candidates) {
    if (MediaRecorder.isTypeSupported(candidate)) {
      return candidate;
    }
  }
  return '';
}

function cleanupResources(session: ActiveRecorderSession | null): void {
  if (!session) return;

  session.tabStream.getTracks().forEach((track) => {
    track.onended = null;
    track.stop();
  });
  session.micStream?.getTracks().forEach((track) => {
    track.onended = null;
    track.stop();
  });

  if (session.audioContext.state !== 'closed') {
    void session.audioContext.close().catch(() => undefined);
  }
}

async function startCapture(payload: {
  streamId: string;
  includeMic: boolean;
  recordingId: string;
  meetingId: string;
  organizationId: string;
  meetingTitle: string;
}): Promise<OffscreenStartResponse> {
  if (activeSession) {
    return { ok: false, error: 'A recording is already active in the offscreen recorder.' };
  }

  let tabStream: MediaStream;
  try {
    const constraints = {
      audio: {
        mandatory: {
          chromeMediaSource: 'tab',
          chromeMediaSourceId: payload.streamId,
        },
      },
      video: false,
    } as unknown as MediaStreamConstraints;

    tabStream = await navigator.mediaDevices.getUserMedia(constraints);
  } catch {
    return {
      ok: false,
      error: 'StandNote needs audio capture permission to record this meeting.',
    };
  }

  const tabAudioTracks = tabStream.getAudioTracks();
  if (tabAudioTracks.length === 0) {
    tabStream.getTracks().forEach((t) => t.stop());
    return {
      ok: false,
      error: 'No audio track was found for this meeting tab.',
    };
  }

  let micStream: MediaStream | null = null;
  let warningMessage: string | null = null;

  if (payload.includeMic) {
    try {
      micStream = await navigator.mediaDevices.getUserMedia({
        audio: {
          echoCancellation: true,
          noiseSuppression: true,
          autoGainControl: true,
        },
        video: false,
      });
    } catch {
      warningMessage =
        'Your microphone is unavailable. Continuing with meeting tab audio only.';
      micStream = null;
    }
  }

  const audioContext = new AudioContext();
  if (audioContext.state === 'suspended') {
    await audioContext.resume();
  }

  const mixedDestination = audioContext.createMediaStreamDestination();

  // Route tab audio to both speakers (preserve playback) and recorder mix.
  const tabSource = audioContext.createMediaStreamSource(tabStream);
  tabSource.connect(audioContext.destination);
  tabSource.connect(mixedDestination);

  // Route microphone ONLY to recorder mix to prevent local echo/feedback.
  if (micStream && micStream.getAudioTracks().length > 0) {
    const micSource = audioContext.createMediaStreamSource(micStream);
    micSource.connect(mixedDestination);
  }

  const mimeType = selectSupportedMimeType();
  const recorderOptions: MediaRecorderOptions = mimeType
    ? { mimeType, audioBitsPerSecond: 128_000 }
    : { audioBitsPerSecond: 128_000 };

  const mediaRecorder = new MediaRecorder(mixedDestination.stream, recorderOptions);
  const resolvedMimeType = mediaRecorder.mimeType || mimeType || 'audio/webm';
  const startedAt = Date.now();

  try {
    await recordingDb.initRecording({
      recordingId: payload.recordingId,
      meetingId: payload.meetingId,
      organizationId: payload.organizationId,
      meetingTitle: payload.meetingTitle,
      mimeType: resolvedMimeType,
      status: 'RECORDING',
      chunkCount: 0,
      totalBytes: 0,
      startedAt,
      updatedAt: startedAt,
    });
  } catch (err) {
    tabStream.getTracks().forEach((t) => t.stop());
    micStream?.getTracks().forEach((t) => t.stop());
    void audioContext.close().catch(() => undefined);
    return {
      ok: false,
      error:
        err instanceof StorageQuotaError
          ? err.message
          : 'Unable to initialize local audio storage.',
    };
  }

  const session: ActiveRecorderSession = {
    recordingId: payload.recordingId,
    mediaRecorder,
    audioContext,
    tabStream,
    micStream,
    mimeType: resolvedMimeType,
    startedAt,
    nextSequence: 0,
    writeQueue: Promise.resolve(),
    storageFailed: false,
  };

  mediaRecorder.ondataavailable = (event: BlobEvent) => {
    if (!event.data || event.data.size === 0 || session.storageFailed) {
      return;
    }
    const seq = session.nextSequence++;
    const chunkBlob = event.data;

    session.writeQueue = session.writeQueue
      .then(() => recordingDb.appendChunk(session.recordingId, seq, chunkBlob))
      .catch((err) => {
        session.storageFailed = true;
        const reason =
          err instanceof StorageQuotaError
            ? err.message
            : 'Local audio storage write failed.';
        void stopCapture(true).finally(() => {
          void chrome.runtime
            .sendMessage({
              type: 'OFFSCREEN_RECORDING_INTERRUPTED',
              payload: { reason },
            })
            .catch(() => undefined);
        });
      });
  };

  tabAudioTracks[0].onended = () => {
    if (activeSession === session) {
      void stopCapture(true).finally(() => {
        void chrome.runtime
          .sendMessage({
            type: 'OFFSCREEN_RECORDING_INTERRUPTED',
            payload: { reason: 'Captured meeting tab audio stream ended.' },
          })
          .catch(() => undefined);
      });
    }
  };

  activeSession = session;
  mediaRecorder.start(1000);

  return {
    ok: true,
    mimeType: resolvedMimeType,
    micActive: Boolean(micStream && micStream.getAudioTracks().length > 0),
    warningMessage,
  };
}

async function stopCapture(interrupted = false): Promise<OffscreenStopResponse> {
  const session = activeSession;
  if (!session) {
    return { ok: false, error: 'No active recording session to stop.' };
  }

  activeSession = null;

  return new Promise<OffscreenStopResponse>((resolve) => {
    const finalize = async () => {
      cleanupResources(session);
      try {
        await session.writeQueue;
        const meta = await recordingDb.updateStatus(
          session.recordingId,
          interrupted ? 'INTERRUPTED' : 'FINALIZED'
        );

        const summary: LocalRecordingSummary = {
          byteLength: meta?.totalBytes ?? 0,
          chunkCount: meta?.chunkCount ?? 0,
          mimeType: session.mimeType,
          durationMs: Math.max(0, Date.now() - session.startedAt),
          completedAt: Date.now(),
        };
        resolve({ ok: true, summary });
      } catch {
        resolve({
          ok: false,
          error: 'Failed to finalize local audio chunks in storage.',
        });
      }
    };

    if (session.mediaRecorder.state === 'inactive') {
      void finalize();
      return;
    }

    session.mediaRecorder.onstop = () => {
      void finalize();
    };
    session.mediaRecorder.stop();
  });
}

chrome.runtime.onMessage.addListener(
  (
    message: ExtensionMessage,
    sender: chrome.runtime.MessageSender,
    sendResponse: (response: OffscreenStartResponse | OffscreenStopResponse) => void
  ) => {
    if (sender.id !== chrome.runtime.id) {
      return false;
    }

    if (message.type === 'OFFSCREEN_START_RECORDING') {
      void startCapture(message.payload).then(sendResponse);
      return true;
    }

    if (message.type === 'OFFSCREEN_STOP_RECORDING') {
      void stopCapture(false).then(sendResponse);
      return true;
    }

    return false;
  }
);
