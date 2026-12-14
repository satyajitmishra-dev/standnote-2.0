import { apiRequest } from './http-client';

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

export const intelligenceApi = {
  getProcessingStatus(meetingId: string): Promise<MeetingProcessingStatusResponse> {
    return apiRequest<MeetingProcessingStatusResponse>(
      `/meetings/${meetingId}/processing-status`
    );
  },

  retryProcessing(meetingId: string): Promise<MeetingProcessingStatusResponse> {
    return apiRequest<MeetingProcessingStatusResponse>(
      `/meetings/${meetingId}/processing/retry`,
      { method: 'POST' }
    );
  },
};
