export type MeetingPlatform = 'GOOGLE_MEET' | 'ZOOM' | 'MICROSOFT_TEAMS' | 'OTHER';

export interface DetectedMeeting {
  isSupported: boolean;
  platform: MeetingPlatform | null;
  platformLabel: string;
  meetingCode: string | null;
  title: string;
  url: string;
  inCallUiDetected: boolean;
}
