import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import {
  RecordingSessionResponse,
  CreateRecordingSessionRequest,
  UpdateRecordingStatusRequest,
  UpdateRecordingMetadataRequest,
  UploadAudioResponse,
  AudioDownloadUrlResponse,
} from '../../types/api';

export const recordingApi = {
  async create(
    orgId: string,
    meetingId: string,
    data?: CreateRecordingSessionRequest
  ): Promise<RecordingSessionResponse> {
    const res = await axiosInstance.post<RecordingSessionResponse>(
      ENDPOINTS.RECORDINGS.CREATE(orgId, meetingId),
      data || {}
    );
    return res.data;
  },

  async list(orgId: string, meetingId: string): Promise<RecordingSessionResponse[]> {
    const res = await axiosInstance.get<RecordingSessionResponse[]>(
      ENDPOINTS.RECORDINGS.LIST_BY_MEETING(orgId, meetingId)
    );
    return res.data;
  },

  async get(recordingId: string): Promise<RecordingSessionResponse> {
    const res = await axiosInstance.get<RecordingSessionResponse>(
      ENDPOINTS.RECORDINGS.DETAIL(recordingId)
    );
    return res.data;
  },

  async updateStatus(
    recordingId: string,
    data: UpdateRecordingStatusRequest
  ): Promise<RecordingSessionResponse> {
    const res = await axiosInstance.patch<RecordingSessionResponse>(
      ENDPOINTS.RECORDINGS.UPDATE_STATUS(recordingId),
      data
    );
    return res.data;
  },

  async updateMetadata(
    recordingId: string,
    data: UpdateRecordingMetadataRequest
  ): Promise<RecordingSessionResponse> {
    const res = await axiosInstance.patch<RecordingSessionResponse>(
      ENDPOINTS.RECORDINGS.UPDATE_METADATA(recordingId),
      data
    );
    return res.data;
  },

  async heartbeat(recordingId: string): Promise<void> {
    await axiosInstance.post(ENDPOINTS.RECORDINGS.HEARTBEAT(recordingId));
  },

  async stop(recordingId: string): Promise<RecordingSessionResponse> {
    const res = await axiosInstance.post<RecordingSessionResponse>(
      ENDPOINTS.RECORDINGS.STOP(recordingId)
    );
    return res.data;
  },

  async cancel(recordingId: string): Promise<RecordingSessionResponse> {
    const res = await axiosInstance.post<RecordingSessionResponse>(
      ENDPOINTS.RECORDINGS.CANCEL(recordingId)
    );
    return res.data;
  },

  async uploadAudio(
    recordingId: string,
    file: File,
    onProgress?: (percent: number) => void,
    signal?: AbortSignal
  ): Promise<UploadAudioResponse> {
    const formData = new FormData();
    formData.append('file', file);

    const res = await axiosInstance.post<UploadAudioResponse>(
      ENDPOINTS.RECORDINGS.UPLOAD(recordingId),
      formData,
      {
        timeout: 10 * 60 * 1000,
        signal,
        onUploadProgress: (progressEvent) => {
          if (progressEvent.total) {
            const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total);
            onProgress?.(percent);
          }
        },
      }
    );
    return res.data;
  },

  async uploadAudioMultipart(
    recordingId: string,
    file: File,
    onProgress?: (percent: number) => void,
    signal?: AbortSignal
  ): Promise<UploadAudioResponse> {
    const partSizeBytes =
      file.size > 200 * 1024 * 1024 ? 10 * 1024 * 1024 : 5 * 1024 * 1024;
    const initRes = await axiosInstance.post<{
      uploadId: string;
      parts: Array<{ partNumber: number; expectedBytes: number; presignedUrl: string }>;
    }>(
      ENDPOINTS.STORAGE.INITIATE_MULTIPART(recordingId),
      {
        fileName: file.name,
        contentType: file.type || 'audio/webm',
        fileSizeBytes: file.size,
        partSizeBytes,
      },
      { signal }
    );

    const { uploadId, parts } = initRes.data;
    const completedParts: Array<{ partNumber: number; eTag: string }> = [];
    const partLoadedBytes = new Map<number, number>();

    const reportTotalProgress = () => {
      if (!onProgress || file.size <= 0) return;
      let loaded = 0;
      partLoadedBytes.forEach((bytes) => {
        loaded += bytes;
      });
      onProgress(Math.min(99, Math.round((loaded * 100) / file.size)));
    };

    const uploadPartWithXhr = (url: string, chunk: Blob, partNumber: number): Promise<string> =>
      new Promise((resolve, reject) => {
        if (signal?.aborted) {
          reject(new DOMException('Upload aborted', 'AbortError'));
          return;
        }
        const xhr = new XMLHttpRequest();
        xhr.open('PUT', url, true);

        const onAbort = () => xhr.abort();
        signal?.addEventListener('abort', onAbort, { once: true });

        xhr.upload.onprogress = (evt) => {
          if (evt.lengthComputable) {
            partLoadedBytes.set(partNumber, evt.loaded);
            reportTotalProgress();
          }
        };

        xhr.onload = () => {
          signal?.removeEventListener('abort', onAbort);
          if (xhr.status >= 200 && xhr.status < 300) {
            partLoadedBytes.set(partNumber, chunk.size);
            reportTotalProgress();
            const eTag = xhr.getResponseHeader('ETag') || `"part-${partNumber}"`;
            resolve(eTag);
          } else {
            const err = new Error(`Storage part ${partNumber} upload failed (HTTP ${xhr.status})`);
            (err as any).status = xhr.status;
            reject(err);
          }
        };

        xhr.onerror = () => {
          signal?.removeEventListener('abort', onAbort);
          const err = new Error(`Network error uploading part ${partNumber}`);
          (err as any).status = 0;
          reject(err);
        };

        xhr.onabort = () => {
          signal?.removeEventListener('abort', onAbort);
          reject(new DOMException('Upload aborted', 'AbortError'));
        };

        xhr.send(chunk);
      });

    const uploadPartWithRetry = async (part: {
      partNumber: number;
      expectedBytes: number;
      presignedUrl: string;
    }) => {
      const start = (part.partNumber - 1) * partSizeBytes;
      const end = Math.min(start + part.expectedBytes, file.size);
      const chunk = file.slice(start, end);

      let lastErr: unknown;
      for (let attempt = 0; attempt < 3; attempt++) {
        if (signal?.aborted) {
          throw new DOMException('Upload aborted', 'AbortError');
        }
        try {
          const eTag = await uploadPartWithXhr(part.presignedUrl, chunk, part.partNumber);
          return { partNumber: part.partNumber, eTag };
        } catch (err: any) {
          lastErr = err;
          if (err?.name === 'AbortError') throw err;
          const status = Number(err?.status ?? 0);
          const retryable = status === 0 || status === 429 || status >= 500;
          if (!retryable || attempt === 2) break;
          partLoadedBytes.set(part.partNumber, 0);
          reportTotalProgress();
          await new Promise((r) => setTimeout(r, 400 * (attempt + 1)));
        }
      }
      throw lastErr instanceof Error ? lastErr : new Error(`Part ${part.partNumber} upload failed`);
    };

    try {
      const concurrency = Math.min(4, Math.max(1, parts.length));
      let nextIndex = 0;

      const workers = Array.from({ length: concurrency }, async () => {
        while (nextIndex < parts.length) {
          const currentIndex = nextIndex++;
          const part = parts[currentIndex];
          const result = await uploadPartWithRetry(part);
          completedParts.push(result);
        }
      });

      await Promise.all(workers);
      completedParts.sort((a, b) => a.partNumber - b.partNumber);

      const completeRes = await axiosInstance.post<UploadAudioResponse>(
        ENDPOINTS.STORAGE.COMPLETE_MULTIPART(recordingId, uploadId),
        { parts: completedParts },
        { signal }
      );
      onProgress?.(100);
      return completeRes.data;
    } catch (err) {
      await axiosInstance.post(ENDPOINTS.STORAGE.ABORT_MULTIPART(recordingId, uploadId)).catch(() => undefined);
      throw err;
    }
  },

  async getDownloadUrl(recordingId: string): Promise<AudioDownloadUrlResponse> {
    const res = await axiosInstance.get<AudioDownloadUrlResponse>(
      ENDPOINTS.RECORDINGS.AUDIO_DOWNLOAD_URL(recordingId)
    );
    return res.data;
  },
};

