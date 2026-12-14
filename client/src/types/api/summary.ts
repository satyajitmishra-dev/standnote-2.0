export type SummaryStatus = 'GENERATING' | 'COMPLETED' | 'FAILED';

export interface MeetingSummaryResponse {
  id: string;
  meetingId: string;
  transcriptionId: string;
  summaryText: string;
  executiveSummary?: string | null;
  keyPoints?: string[] | null;
  status: SummaryStatus;
  modelUsed?: string | null;
  errorMessage?: string | null;
  createdAt: string;
  updatedAt: string;
}

