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
    const partSizeBytes =
      blob.size > 200 * 1024 * 1024 ? 10 * 1024 * 1024 : 5 * 1024 * 1024;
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
    const uploadPartWithRetry = async (part: {
      partNumber: number;
      expectedBytes: number;
      presignedUrl: string;
    }) => {
      const start = (part.partNumber - 1) * partSizeBytes;
      const end = Math.min(start + part.expectedBytes, blob.size);
      const chunk = blob.slice(start, end);

      let lastErr: unknown;
      for (let attempt = 0; attempt < 3; attempt++) {
        try {
          const putRes = await fetch(part.presignedUrl, {
            method: 'PUT',
            body: chunk,
          });
          if (putRes.ok) {
            const eTag = putRes.headers.get('ETag') || `"part-${part.partNumber}"`;
            return { partNumber: part.partNumber, eTag };
          }
          const retryable = putRes.status === 429 || putRes.status >= 500;
          lastErr = new Error(`Storage part ${part.partNumber} upload failed (HTTP ${putRes.status})`);
          if (!retryable || attempt === 2) break;
        } catch (err) {
          lastErr = err;
          if (attempt === 2) break;
        }
        await new Promise((r) => setTimeout(r, 400 * (attempt + 1)));
      }
      throw lastErr instanceof Error ? lastErr : new Error(`Part ${part.partNumber} upload failed`);
    };

    try {
      const concurrency = Math.min(4, Math.max(1, initRes.parts.length));
      let nextIndex = 0;

      const workers = Array.from({ length: concurrency }, async () => {
        while (nextIndex < initRes.parts.length) {
          const currentIndex = nextIndex++;
          const result = await uploadPartWithRetry(initRes.parts[currentIndex]);
          completedParts.push(result);
        }
      });

      await Promise.all(workers);
      completedParts.sort((a, b) => a.partNumber - b.partNumber);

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
