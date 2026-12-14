export type TranscriptionStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'CANCELLED';

export interface TranscriptionResponse {
  id: string;
  recordingSessionId: string;
  status: TranscriptionStatus;
  provider?: string | null;
  model?: string | null;
  transcriptText?: string | null;
  fullText?: string | null;
  durationSeconds?: number | null;
  language?: string | null;
  confidenceScore?: number | null;
  errorCode?: string | null;
  errorMessage?: string | null;
  startedAt?: string | null;
  completedAt?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface TranscriptSegmentResponse {
  id: string;
  transcriptionId: string;
  sequenceNumber?: number;
  segmentIndex?: number;
  startTimeSeconds?: number;
  endTimeSeconds?: number;
  startTime?: number;
  endTime?: number;
  text: string;
  speakerLabel?: string | null;
}
