import { apiRequest } from './http-client';
import { MeetingPlatform } from '../types/meeting';

export interface CreateMeetingRequest {
  title: string;
  description?: string;
  meetingUrl?: string;
  platform: MeetingPlatform;
}

export interface MeetingResponse {
  id: string;
  organizationId: string;
  title: string;
  description?: string | null;
  meetingUrl?: string | null;
  platform: MeetingPlatform;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export const meetingApi = {
  create(organizationId: string, payload: CreateMeetingRequest): Promise<MeetingResponse> {
    return apiRequest<MeetingResponse>(`/organizations/${organizationId}/meetings`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },
};
