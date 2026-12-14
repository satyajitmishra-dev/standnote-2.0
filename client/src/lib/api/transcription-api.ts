import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import { TranscriptionResponse, TranscriptSegmentResponse } from '../../types/api';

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

  async getByRecording(recordingId: string): Promise<TranscriptionResponse> {
    const res = await axiosInstance.get<TranscriptionResponse>(
      ENDPOINTS.TRANSCRIPTIONS.BY_RECORDING(recordingId)
    );
    return res.data;
  },

  async getSegments(transcriptionId: string): Promise<TranscriptSegmentResponse[]> {
    const res = await axiosInstance.get<TranscriptSegmentResponse[]>(
      ENDPOINTS.TRANSCRIPTIONS.SEGMENTS(transcriptionId)
    );
    return res.data;
  },
};

