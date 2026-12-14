import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';

export type MeetingProcessingStatus =
  | 'NOT_STARTED'
  | 'AWAITING_AUDIO'
  | 'QUEUED'
  | 'TRANSCRIBING'
  | 'GENERATING_SUMMARY'
  | 'EXTRACTING_INSIGHTS'
  | 'COMPLETED'
  | 'PARTIALLY_COMPLETED'
  | 'FAILED';

export interface MeetingProcessingStatusResponse {
  meetingId: string;
  status: MeetingProcessingStatus;
  currentStage: string;
  completedStages: string[];
  failedStages: string[];
  retryAvailable: boolean;
  partialReport: boolean;
  lastErrorMessage?: string | null;
}

export const processingApi = {
  async getStatus(
    meetingId: string,
    signal?: AbortSignal
  ): Promise<MeetingProcessingStatusResponse> {
    const res = await axiosInstance.get<MeetingProcessingStatusResponse>(
      ENDPOINTS.PROCESSING.STATUS(meetingId),
      { signal }
    );
    return res.data;
  },

  async retry(meetingId: string): Promise<MeetingProcessingStatusResponse> {
    const res = await axiosInstance.post<MeetingProcessingStatusResponse>(
      ENDPOINTS.PROCESSING.RETRY(meetingId)
    );
    return res.data;
  },

  async cancel(meetingId: string): Promise<MeetingProcessingStatusResponse> {
    const res = await axiosInstance.post<MeetingProcessingStatusResponse>(
      ENDPOINTS.PROCESSING.CANCEL(meetingId)
    );
    return res.data;
  },
};
