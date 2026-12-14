import { apiRequest } from './http-client';

export type BackendRecordingStatus =
  | 'CREATED'
  | 'RECORDING'
  | 'STOPPED'
  | 'UPLOADING'
  | 'UPLOADED'
  | 'FAILED'
  | 'CANCELLED';

export interface RecordingSessionResponse {
  id: string;
  meetingId: string;
  organizationId: string;
  status: BackendRecordingStatus;
  startedAt?: string | null;
  stoppedAt?: string | null;
  durationSeconds?: number | null;
  fileName?: string | null;
  mimeType?: string | null;
  fileSizeBytes?: number | null;
  createdAt: string;
  updatedAt: string;
}

export interface AudioUploadResponse {
  recordingSessionId: string;
  status: BackendRecordingStatus;
  asset: {
    id: string;
    originalFileName: string;
    contentType: string;
    fileSizeBytes: number;
    checksumSha256: string;
    uploadedAt: string;
  };
  message: string;
}

export const recordingApi = {
  createSession(
    organizationId: string,
    meetingId: string
  ): Promise<RecordingSessionResponse> {
    return apiRequest<RecordingSessionResponse>(
      `/organizations/${organizationId}/meetings/${meetingId}/recordings`,
      { method: 'POST' }
    );
  },

  start(recordingId: string): Promise<RecordingSessionResponse> {
    return apiRequest<RecordingSessionResponse>(`/recordings/${recordingId}/start`, {
      method: 'PATCH',
    });
  },

  stop(recordingId: string): Promise<RecordingSessionResponse> {
    return apiRequest<RecordingSessionResponse>(`/recordings/${recordingId}/stop`, {
      method: 'PATCH',
    });
  },

  cancel(recordingId: string): Promise<RecordingSessionResponse> {
    return apiRequest<RecordingSessionResponse>(`/recordings/${recordingId}/cancel`, {
      method: 'PATCH',
    });
  },

  getDetails(recordingId: string): Promise<RecordingSessionResponse> {
    return apiRequest<RecordingSessionResponse>(`/recordings/${recordingId}`);
  },

  uploadAudio(
    recordingId: string,
    blob: Blob,
    fileName: string
  ): Promise<AudioUploadResponse> {
    const formData = new FormData();
    const file = new File([blob], fileName, {
      type: blob.type || 'audio/webm',
    });
    formData.append('file', file);

    return apiRequest<AudioUploadResponse>(`/recordings/${recordingId}/upload`, {
      method: 'POST',
      body: formData,
    });
  },
};
