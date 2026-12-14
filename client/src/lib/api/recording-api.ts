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

  async getDownloadUrl(recordingId: string): Promise<AudioDownloadUrlResponse> {
    const res = await axiosInstance.get<AudioDownloadUrlResponse>(
      ENDPOINTS.RECORDINGS.AUDIO_DOWNLOAD_URL(recordingId)
    );
    return res.data;
  },
};

