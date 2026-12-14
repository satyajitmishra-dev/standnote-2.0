import { MeetingProcessingStatus } from '../api/intelligence-api';
import { BackendRecordingStatus } from '../api/recording-api';

export type ExtensionRecordingStatus =
  | 'IDLE'
  | 'INITIALIZING'
  | 'RECORDING'
  | 'STOPPING'
  | 'UPLOADING'
  | 'PROCESSING'
  | 'COMPLETED'
  | 'FAILED';

export interface LocalRecordingSummary {
  byteLength: number;
  chunkCount: number;
  mimeType: string;
  durationMs: number;
  completedAt: number;
}

export interface RecordingStateSnapshot {
  status: ExtensionRecordingStatus;
  tabId: number | null;
  meetingId: string | null;
  recordingId: string | null;
  backendStatus: BackendRecordingStatus | null;
  meetingTitle: string;
  meetingUrl: string;
  meetingCode: string | null;
  organizationId: string;
  startedAt: number | null;
  includeMic: boolean;
  micActive: boolean;
  hasLocalAudio: boolean;
  pipelineStatus: MeetingProcessingStatus | null;
  warningMessage: string | null;
  errorMessage: string | null;
  lastSummary: LocalRecordingSummary | null;
}

export const INITIAL_RECORDING_STATE: RecordingStateSnapshot = {
  status: 'IDLE',
  tabId: null,
  meetingId: null,
  recordingId: null,
  backendStatus: null,
  meetingTitle: '',
  meetingUrl: '',
  meetingCode: null,
  organizationId: '',
  startedAt: null,
  includeMic: true,
  micActive: false,
  hasLocalAudio: false,
  pipelineStatus: null,
  warningMessage: null,
  errorMessage: null,
  lastSummary: null,
};
