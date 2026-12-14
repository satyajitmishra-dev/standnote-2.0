import { DetectedMeeting, MeetingPlatform } from './meeting';
import { LocalRecordingSummary, RecordingStateSnapshot } from './recording';

export interface StartRecordingPayload {
  tabId: number;
  streamId: string;
  meetingTitle: string;
  meetingUrl: string;
  meetingCode: string | null;
  platform: MeetingPlatform;
  organizationId: string;
  includeMic: boolean;
}

export type ExtensionMessage =
  | { type: 'DETECT_MEETING' }
  | { type: 'GET_RECORDING_STATE' }
  | { type: 'START_RECORDING'; payload: StartRecordingPayload }
  | { type: 'STOP_RECORDING' }
  | { type: 'RETRY_UPLOAD' }
  | { type: 'REFRESH_PROCESSING_STATUS' }
  | { type: 'RESET_RECORDING_STATE' }
  | {
      type: 'MEETING_ENDED';
      payload: { reason: string; meetingCode: string | null };
    }
  | {
      type: 'OFFSCREEN_START_RECORDING';
      payload: {
        streamId: string;
        includeMic: boolean;
        recordingId: string;
        meetingId: string;
        organizationId: string;
        meetingTitle: string;
      };
    }
  | { type: 'OFFSCREEN_STOP_RECORDING' }
  | { type: 'OFFSCREEN_RECORDING_INTERRUPTED'; payload: { reason: string } };

export interface DetectMeetingResponse {
  ok: boolean;
  meeting: DetectedMeeting | null;
}

export interface RecordingStateResponse {
  ok: boolean;
  state: RecordingStateSnapshot;
  error?: string;
}

export interface OffscreenStartResponse {
  ok: boolean;
  mimeType?: string;
  micActive?: boolean;
  warningMessage?: string | null;
  error?: string;
}

export interface OffscreenStopResponse {
  ok: boolean;
  summary?: LocalRecordingSummary;
  error?: string;
}
