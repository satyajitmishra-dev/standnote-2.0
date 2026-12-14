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

  async uploadAudioMultipart(
    recordingId: string,
    blob: Blob,
    fileName: string
  ): Promise<AudioUploadResponse> {
    const partSizeBytes = 10 * 1024 * 1024;
    const initRes = await apiRequest<{
      uploadId: string;
      parts: Array<{ partNumber: number; expectedBytes: number; presignedUrl: string }>;
    }>(`/recordings/${recordingId}/uploads/initiate`, {
      method: 'POST',
      body: JSON.stringify({
        fileName,
        contentType: blob.type || 'audio/webm',
        fileSizeBytes: blob.size,
        partSizeBytes,
      }),
    });

    const completedParts: Array<{ partNumber: number; eTag: string }> = [];
    try {
      for (const part of initRes.parts) {
        const start = (part.partNumber - 1) * partSizeBytes;
        const end = Math.min(start + part.expectedBytes, blob.size);
        const chunk = blob.slice(start, end);

        const putRes = await fetch(part.presignedUrl, {
          method: 'PUT',
          body: chunk,
        });
        if (!putRes.ok) {
          throw new Error(`Storage part upload failed (HTTP ${putRes.status})`);
        }
        const eTag = putRes.headers.get('ETag') || `"part-${part.partNumber}"`;
        completedParts.push({ partNumber: part.partNumber, eTag });
      }

      return await apiRequest<AudioUploadResponse>(
        `/recordings/${recordingId}/uploads/${initRes.uploadId}/complete`,
        {
          method: 'POST',
          body: JSON.stringify({ parts: completedParts }),
        }
      );
    } catch (err) {
      await apiRequest(`/recordings/${recordingId}/uploads/${initRes.uploadId}/abort`, {
        method: 'POST',
      }).catch(() => undefined);
      throw err;
    }
  },

  getStorageUsage(): Promise<{
    plan: string;
    planName: string;
    overQuota: boolean;
    warningLevel: string;
    storage: { limitBytes: number; usedBytes: number; availableBytes: number; usagePercentage: number; maxUploadBytes: number };
  }> {
    return apiRequest('/storage/usage');
  },
};
