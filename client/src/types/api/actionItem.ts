export type BackendActionItemStatus = 'PENDING' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type BackendActionItemPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export interface CreateActionItemRequest {
  description: string;
  priority?: BackendActionItemPriority;
  assigneeId?: string | null;
  dueDate?: string | null;
}

export interface UpdateActionItemRequest {
  description?: string;
  priority?: BackendActionItemPriority;
  assigneeId?: string | null;
  dueDate?: string | null;
  status?: BackendActionItemStatus;
}

export interface UpdateActionItemStatusRequest {
  status: BackendActionItemStatus;
}

export interface ActionItemResponse {
  id: string;
  meetingId: string;
  description: string;
  status: BackendActionItemStatus;
  priority: BackendActionItemPriority;
  assigneeId?: string | null;
  assigneeName?: string | null;
  dueDate?: string | null;
  createdById?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateDecisionRequest {
  decisionText: string;
  context?: string;
}

export interface UpdateDecisionRequest {
  decisionText?: string;
  context?: string;
}

export interface MeetingDecisionResponse {
  id: string;
  meetingId: string;
  title?: string | null;
  description?: string | null;
  decisionText?: string | null;
  sourceText?: string | null;
  context?: string | null;
  createdById?: string;
  createdAt: string;
  updatedAt: string;
}

export type BackendOpenQuestionStatus = 'OPEN' | 'RESOLVED' | 'ANSWERED';

export interface CreateOpenQuestionRequest {
  questionText: string;
}

export interface UpdateOpenQuestionRequest {
  questionText?: string;
  status?: BackendOpenQuestionStatus;
}

export interface OpenQuestionResponse {
  id: string;
  meetingId: string;
  question?: string | null;
  questionText?: string | null;
  context?: string | null;
  status: BackendOpenQuestionStatus;
  createdById?: string;
  createdAt: string;
  updatedAt: string;
}

export type ExtractionJobStatus = 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED';

export interface ActionExtractionJobResponse {
  jobId: string;
  meetingId: string;
  status: ExtractionJobStatus;
  errorMessage?: string | null;
  extractedCount?: number;
  createdAt: string;
  completedAt?: string | null;
}

