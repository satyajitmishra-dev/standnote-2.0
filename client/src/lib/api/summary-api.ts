import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import { MeetingSummaryResponse } from '../../types/api';

export const summaryApi = {
  async generate(transcriptionId: string): Promise<MeetingSummaryResponse> {
    const res = await axiosInstance.post<MeetingSummaryResponse>(
      ENDPOINTS.SUMMARIES.GENERATE(transcriptionId)
    );
    return res.data;
  },

  async get(summaryId: string): Promise<MeetingSummaryResponse> {
    const res = await axiosInstance.get<MeetingSummaryResponse>(
      ENDPOINTS.SUMMARIES.DETAIL(summaryId)
    );
    return res.data;
  },

  async getByMeeting(meetingId: string): Promise<MeetingSummaryResponse | null> {
    try {
      const res = await axiosInstance.get<MeetingSummaryResponse>(
        ENDPOINTS.SUMMARIES.BY_MEETING(meetingId)
      );
      return res.data;
    } catch (err: any) {
      if (err?.response?.status === 404) {
        return null;
      }
      throw err;
    }
  },

  async getByTranscription(transcriptionId: string): Promise<MeetingSummaryResponse | null> {
    try {
      const res = await axiosInstance.get<MeetingSummaryResponse>(
        ENDPOINTS.SUMMARIES.BY_TRANSCRIPTION(transcriptionId)
      );
      return res.data;
    } catch (err: any) {
      if (err?.response?.status === 404) {
        return null;
      }
      throw err;
    }
  },
};

