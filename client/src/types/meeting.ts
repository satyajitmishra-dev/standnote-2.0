export type MeetingStatus = 'completed' | 'processing' | 'scheduled' | 'failed';
export type MeetingType = 'standup' | '1-on-1' | 'sprint_planning' | 'architecture' | 'executive' | 'client';
export type ActionItemPriority = 'high' | 'medium' | 'low';
export type ActionItemStatus = 'pending' | 'in_progress' | 'completed' | 'canceled';

export interface Participant {
  id: string;
  name: string;
  email: string;
  avatar?: string;
  role?: string;
}

export interface TranscriptWord {
  word: string;
  start: number; // in seconds
  end: number;
}

export interface TranscriptSegment {
  id: string;
  speakerId: string;
  speakerName: string;
  startTime: number; // seconds
  endTime: number; // seconds
  text: string;
  isImportant?: boolean;
  words?: TranscriptWord[];
}

export interface ActionItem {
  id: string;
  meetingId: string;
  task: string;
  assigneeName: string;
  assigneeEmail?: string;
  priority: ActionItemPriority;
  status: ActionItemStatus;
  dueDate: string;
  createdAt: string;
}

export interface MeetingSummary {
  executiveSummary: string;
  keyPoints: string[];
  decisions: string[];
  questionsRaised: string[];
  actionItems: Array<{
    task: string;
    assignee: string;
    priority: string;
    dueDate?: string;
  }>;
}

export interface Meeting {
  id: string;
  title: string;
  description?: string;
  date: string;
  durationSeconds: number;
  type: MeetingType;
  status: MeetingStatus;
  participants: Participant[];
  audioUrl?: string;
  mimeType?: string;
  mediaFileName?: string;
  summary?: MeetingSummary;
  transcript?: TranscriptSegment[];
  actionItems?: ActionItem[];
  tags: string[];
  storageSizeMb?: number;
}

export interface MeetingStats {
  totalMeetings: number;
  totalDurationMinutes: number;
  pendingActionItems: number;
  completedMeetingsCount: number;
  recentActivityCount: number;
}

export interface MeetingFilterOptions {
  searchQuery: string;
  typeFilter: 'all' | MeetingType;
  statusFilter: 'all' | MeetingStatus;
  sortBy: 'date_desc' | 'date_asc' | 'duration_desc' | 'title_asc';
  dateRange: 'all' | 'today' | 'week' | 'month';
}
