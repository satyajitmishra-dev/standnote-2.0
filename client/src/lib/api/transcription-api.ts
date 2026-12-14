import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import { PageResponse, TranscriptionResponse, TranscriptSegmentResponse } from '../../types/api';

export const transcriptionApi = {
  async start(recordingId: string): Promise<TranscriptionResponse> {
    const res = await axiosInstance.post<TranscriptionResponse>(
      ENDPOINTS.TRANSCRIPTIONS.START(recordingId)
    );
    return res.data;
  },

  async get(transcriptionId: string): Promise<TranscriptionResponse> {
    const res = await axiosInstance.get<TranscriptionResponse>(
      ENDPOINTS.TRANSCRIPTIONS.DETAIL(transcriptionId)
    );
    return res.data;
  },

  async listByRecording(recordingId: string): Promise<TranscriptionResponse[]> {
    const res = await axiosInstance.get<TranscriptionResponse[] | TranscriptionResponse>(
      ENDPOINTS.TRANSCRIPTIONS.BY_RECORDING(recordingId)
    );
    return Array.isArray(res.data) ? res.data : res.data ? [res.data] : [];
  },

  async getByRecording(recordingId: string): Promise<TranscriptionResponse | null> {
    const list = await this.listByRecording(recordingId);
    if (list.length === 0) return null;
    return list.find((t) => t.status === 'COMPLETED') || list[0];
  },

  async getSegments(transcriptionId: string): Promise<TranscriptSegmentResponse[]> {
    const res = await axiosInstance.get<
      PageResponse<TranscriptSegmentResponse> | TranscriptSegmentResponse[]
    >(ENDPOINTS.TRANSCRIPTIONS.SEGMENTS(transcriptionId), {
      params: { page: 0, size: 500 },
    });
    if (Array.isArray(res.data)) {
      return res.data;
    }
    return Array.isArray(res.data?.content) ? res.data.content : [];
  },
};
