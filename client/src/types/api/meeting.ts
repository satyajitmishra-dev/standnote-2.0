export type BackendMeetingType = 'SCHEDULED' | 'INSTANT' | 'UPLOADED';
export type BackendMeetingPlatform = 'GOOGLE_MEET' | 'ZOOM' | 'MICROSOFT_TEAMS' | 'OTHER';
export type BackendMeetingStatus = 'SCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';

export interface CreateMeetingRequest {
  title: string;
  description?: string;
  meetingUrl?: string;
  platform: BackendMeetingPlatform;
  scheduledAt?: string;
  scheduledStartTime?: string;
  meetingType?: BackendMeetingType;
}

export interface UpdateMeetingRequest {
  title?: string;
  description?: string;
  scheduledStartTime?: string;
}

export interface UpdateMeetingStatusRequest {
  status: BackendMeetingStatus;
}

export interface MeetingResponse {
  id: string;
  organizationId: string;
  title: string;
  description?: string | null;
  meetingType: BackendMeetingType;
  status: BackendMeetingStatus;
  scheduledStartTime?: string | null;
  actualStartTime?: string | null;
  actualEndTime?: string | null;
  createdById: string;
  createdAt: string;
  updatedAt: string;
}

