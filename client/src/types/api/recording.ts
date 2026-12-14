export type RecordingSource = 'CHROME_EXTENSION' | 'WEB_APP' | 'FILE_UPLOAD';
export type RecordingStatus =
  | 'CREATED'
  | 'RECORDING'
  | 'STOPPED'
  | 'UPLOADING'
  | 'UPLOADED'
  | 'FAILED'
  | 'CANCELLED';

export interface CreateRecordingSessionRequest {
  source?: RecordingSource;
  durationSeconds?: number;
}

export interface UpdateRecordingStatusRequest {
  status: RecordingStatus;
  errorMessage?: string;
}

export interface UpdateRecordingMetadataRequest {
  durationSeconds?: number;
  title?: string;
  notes?: string;
}

export interface RecordingSessionResponse {
  id: string;
  meetingId: string;
  createdById: string;
  status: RecordingStatus;
  source: RecordingSource;
  durationSeconds?: number | null;
  mimeType?: string | null;
  fileName?: string | null;
  errorMessage?: string | null;
  startedAt?: string | null;
  stoppedAt?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface UploadAudioResponse {
  recordingSessionId: string;
  audioAssetId: string;
  storagePath: string;
  fileSizeBytes: number;
  format: string;
}

export interface AudioDownloadUrlResponse {
  recordingSessionId?: string;
  downloadUrl: string;
  expiresInSeconds: number;
  contentType?: string;
  fileName?: string;
  format?: string;
  fileSizeBytes?: number;
}
