export type SummaryStatus = 'PENDING' | 'PROCESSING' | 'GENERATING' | 'COMPLETED' | 'FAILED';

export interface StructuredSummaryContent {
  executiveSummary?: string | null;
  overview?: {
    purpose?: string | null;
    mainSubjects?: string[];
    generalOutcome?: string | null;
  } | null;
  topics?: Array<{ topic: string; summary: string }>;
  discussionPoints?: Array<{ point: string; speakerOrContext?: string | null }>;
  highlights?: string[];
  decisions?: Array<{ title: string; description?: string | null }>;
  questions?: Array<{ question: string; context?: string | null }>;
  conclusions?: string[];
}

export interface MeetingSummaryResponse {
  id: string;
  meetingId: string;
  transcriptionId: string;
  summaryText: string;
  executiveSummary?: string | null;
  structuredContent?: StructuredSummaryContent | null;
  keyPoints?: string[] | null;
  status: SummaryStatus;
  modelName?: string | null;
  modelUsed?: string | null;
  errorCode?: string | null;
  errorMessage?: string | null;
  generatedAt?: string | null;
  createdAt: string;
  updatedAt: string;
}
