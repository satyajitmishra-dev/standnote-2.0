export type TranscriptionStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';

export interface TranscriptionResponse {
  id: string;
  recordingSessionId: string;
  status: TranscriptionStatus;
  fullText?: string | null;
  language?: string | null;
  confidenceScore?: number | null;
  errorMessage?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface TranscriptSegmentResponse {
  id: string;
  transcriptionId: string;
  segmentIndex: number;
  startTime: number;
  endTime: number;
  text: string;
  speakerLabel?: string | null;
}

