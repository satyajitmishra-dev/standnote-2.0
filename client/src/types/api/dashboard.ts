export interface DashboardOverviewResponse {
  totalMeetings: number;
  totalDurationMinutes: number;
  totalRecordings: number;
  totalTranscriptions: number;
  pendingActionItems: number;
  completedActionItems: number;
}

export interface RecentMeetingResponse {
  id: string;
  title: string;
  meetingType: string;
  status: string;
  durationSeconds?: number | null;
  scheduledStartTime?: string | null;
  actualStartTime?: string | null;
  createdAt: string;
}

export interface UpcomingMeetingResponse {
  id: string;
  title: string;
  scheduledStartTime: string;
  description?: string | null;
}

export interface PendingActionItemResponse {
  id: string;
  meetingId: string;
  meetingTitle?: string | null;
  description: string;
  priority: string;
  dueDate?: string | null;
  assigneeName?: string | null;
}

export interface ActivityItemResponse {
  id: string;
  activityType: string;
  description: string;
  entityId?: string | null;
  createdAt: string;
  userFullName?: string | null;
}

export interface DashboardInsightsResponse {
  meetingsThisWeek: number;
  meetingsLastWeek: number;
  actionItemCompletionRate: number;
  topKeywords: string[];
}

