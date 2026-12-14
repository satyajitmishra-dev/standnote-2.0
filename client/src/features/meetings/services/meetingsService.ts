import { meetingApi } from '../../../lib/api/meeting-api';
import { recordingApi } from '../../../lib/api/recording-api';
import { transcriptionApi } from '../../../lib/api/transcription-api';
import { summaryApi } from '../../../lib/api/summary-api';
import { actionItemApi } from '../../../lib/api/action-item-api';
import { dashboardApi } from '../../../lib/api/dashboard-api';
import {
  Meeting,
  MeetingStats,
  MeetingStatus,
  MeetingType,
  TranscriptSegment,
  ActionItem,
  MeetingSummary,
} from '../../../types/meeting';
import { MeetingResponse } from '../../../types/api';

function getActiveOrgId(): string {
  return localStorage.getItem('standnote_active_org') || '';
}

function mapBackendStatusToUI(status: string): MeetingStatus {
  switch (status) {
    case 'COMPLETED':
      return 'completed';
    case 'IN_PROGRESS':
      return 'processing';
    case 'SCHEDULED':
      return 'scheduled';
    case 'CANCELLED':
    case 'FAILED':
      return 'failed';
    default:
      return 'completed';
  }
}

function mapBackendTypeToUI(type: string): MeetingType {
  switch (type) {
    case 'UPLOADED':
      return 'architecture';
    case 'INSTANT':
      return 'standup';
    case 'SCHEDULED':
      return 'sprint_planning';
    default:
      return 'standup';
  }
}

function mapBackendMeetingToUI(dto: MeetingResponse): Meeting {
  let duration = 0;
  if (dto.actualStartTime && dto.actualEndTime) {
    const diff = (new Date(dto.actualEndTime).getTime() - new Date(dto.actualStartTime).getTime()) / 1000;
    if (diff > 5) duration = Math.round(diff);
  }

  return {
    id: dto.id,
    title: dto.title,
    description: dto.description || undefined,
    date: dto.scheduledStartTime || dto.actualStartTime || dto.createdAt,
    durationSeconds: duration,
    type: mapBackendTypeToUI(dto.meetingType),
    status: mapBackendStatusToUI(dto.status),
    participants: [
      { id: dto.createdById, name: 'Host', email: '', role: 'Host' },
    ],
    tags: [dto.meetingType, dto.status],
    storageSizeMb: 0,
    actionItems: [],
    transcript: [],
  };
}

export const meetingsService = {
  async getMeetings(explicitOrgId?: string, signal?: AbortSignal): Promise<Meeting[]> {
    const orgId = explicitOrgId || getActiveOrgId();
    if (!orgId) return [];

    try {
      const page = await meetingApi.list(orgId, { page: 0, size: 50 }, signal);
      return page.content.map(mapBackendMeetingToUI);
    } catch (err: any) {
      if (err?.name === 'CanceledError' || err?.message === 'canceled') {
        return [];
      }
      throw err;
    }
  },

  async getMeetingById(id: string, explicitOrgId?: string, signal?: AbortSignal): Promise<Meeting> {
    const orgId = explicitOrgId || getActiveOrgId();
    if (!orgId) {
      throw new Error('No active organization selected');
    }

    const meetingDto = await meetingApi.get(orgId, id, signal);
    const meeting = mapBackendMeetingToUI(meetingDto);

    // Parallel fetch related media, transcript, summary, and action items
    try {
      const [recordings, summaryDto, actionItemDtos, decisionDtos, questionDtos] =
        await Promise.allSettled([
          recordingApi.list(orgId, id),
          summaryApi.getByMeeting(id),
          actionItemApi.list(id),
          actionItemApi.listDecisions(id),
          actionItemApi.listQuestions(id),
        ]);

      // Handle recordings & transcription
      if (recordings.status === 'fulfilled' && recordings.value.length > 0) {
        const recording =
          recordings.value.find((r) => r.status === 'UPLOADED') || recordings.value[0];

        if (recording.durationSeconds && recording.durationSeconds > 0) {
          meeting.durationSeconds = Math.round(recording.durationSeconds);
        }
        if (recording.mimeType) {
          meeting.mimeType = recording.mimeType;
        }
        if (recording.fileName) {
          meeting.mediaFileName = recording.fileName;
        }

        try {
          const download = await recordingApi.getDownloadUrl(recording.id);
          meeting.audioUrl = download.downloadUrl;
          if (download.contentType) {
            meeting.mimeType = download.contentType;
          }
          if (download.fileName) {
            meeting.mediaFileName = download.fileName;
          }
        } catch (_e) {
          // Download URL optional
        }

        try {
          const transcription = await transcriptionApi.getByRecording(recording.id);
          if (transcription?.durationSeconds && transcription.durationSeconds > 0) {
            meeting.durationSeconds = Math.round(transcription.durationSeconds);
          }
          if (transcription?.id) {
            const segments = await transcriptionApi.getSegments(transcription.id);
            if (segments.length > 0) {
              meeting.transcript = segments.map(
                (s): TranscriptSegment => ({
                  id: s.id,
                  speakerId: s.speakerLabel || 'Speaker 1',
                  speakerName: s.speakerLabel || 'Speaker 1',
                  startTime: s.startTimeSeconds ?? s.startTime ?? 0,
                  endTime: s.endTimeSeconds ?? s.endTime ?? 0,
                  text: s.text,
                })
              );
            } else {
              const fallbackText = (transcription.transcriptText || transcription.fullText || '').trim();
              if (fallbackText) {
                meeting.transcript = [
                  {
                    id: transcription.id,
                    speakerId: 'Speaker 1',
                    speakerName: 'Speaker 1',
                    startTime: 0,
                    endTime: meeting.durationSeconds || 0,
                    text: fallbackText,
                  },
                ];
              }
            }
          }
        } catch (_e) {
          // Transcription may not be completed yet
        }
      }

      // Handle Summary
      if (summaryDto.status === 'fulfilled' && summaryDto.value) {
        const s = summaryDto.value;
        const sc = s.structuredContent;
        const decisionsList =
          decisionDtos.status === 'fulfilled' && decisionDtos.value.length > 0
            ? decisionDtos.value
                .map((d) => {
                  if (d.title && d.description) return `${d.title}: ${d.description}`;
                  return d.title || d.description || d.decisionText || '';
                })
                .filter(Boolean)
            : (sc?.decisions || [])
                .map((d) => (d.description ? `${d.title}: ${d.description}` : d.title))
                .filter(Boolean);

        const questionsList =
          questionDtos.status === 'fulfilled' && questionDtos.value.length > 0
            ? questionDtos.value
                .map((q) => q.question || q.questionText || '')
                .filter(Boolean)
            : (sc?.questions || []).map((q) => q.question).filter(Boolean);

        const keyPoints =
          (s.keyPoints && s.keyPoints.length > 0 ? s.keyPoints : null) ||
          (sc?.highlights && sc.highlights.length > 0 ? sc.highlights : null) ||
          (sc?.topics && sc.topics.length > 0
            ? sc.topics.map((t) => (t.summary ? `${t.topic}: ${t.summary}` : t.topic))
            : null) ||
          (sc?.discussionPoints && sc.discussionPoints.length > 0
            ? sc.discussionPoints.map((p) => p.point)
            : []);

        const actionsList =
          actionItemDtos.status === 'fulfilled'
            ? actionItemDtos.value.map((a) => ({
                task: a.description,
                assignee: a.assigneeName || 'Team Member',
                priority: a.priority.toLowerCase(),
                dueDate: a.dueDate || undefined,
              }))
            : [];

        meeting.summary = {
          executiveSummary: s.executiveSummary || sc?.executiveSummary || s.summaryText,
          keyPoints,
          decisions: decisionsList,
          questionsRaised: questionsList,
          actionItems: actionsList,
        };
      }

      // Handle Action Items
      if (actionItemDtos.status === 'fulfilled') {
        meeting.actionItems = actionItemDtos.value.map(
          (a): ActionItem => ({
            id: a.id,
            meetingId: a.meetingId,
            task: a.description,
            assigneeName: a.assigneeName || 'Team Member',
            priority: (a.priority?.toLowerCase() as any) || 'medium',
            status: (a.status?.toLowerCase() as any) || 'pending',
            dueDate: a.dueDate || new Date().toISOString(),
            createdAt: a.createdAt,
          })
        );
      }
    } catch (_e) {
      // Best-effort enrichment
    }

    return meeting;
  },

  async getMeetingStats(explicitOrgId?: string): Promise<MeetingStats> {
    const orgId = explicitOrgId || getActiveOrgId();
    if (!orgId) {
      return {
        totalMeetings: 0,
        totalDurationMinutes: 0,
        pendingActionItems: 0,
        completedMeetingsCount: 0,
        recentActivityCount: 0,
      };
    }

    try {
      const overview = await dashboardApi.getOverview(orgId);
      return {
        totalMeetings: overview.totalMeetings,
        totalDurationMinutes: overview.totalDurationMinutes,
        pendingActionItems: overview.pendingActionItems,
        completedMeetingsCount: overview.completedActionItems,
        recentActivityCount: overview.totalRecordings,
      };
    } catch (_e) {
      return {
        totalMeetings: 0,
        totalDurationMinutes: 0,
        pendingActionItems: 0,
        completedMeetingsCount: 0,
        recentActivityCount: 0,
      };
    }
  },

  async createMeeting(meeting: Partial<Meeting>, explicitOrgId?: string): Promise<Meeting> {
    const orgId = explicitOrgId || getActiveOrgId();
    if (!orgId) throw new Error('No active organization');

    const created = await meetingApi.create(orgId, {
      title: (meeting.title || 'Untitled Meeting').slice(0, 255),
      description: meeting.description,
      platform: 'OTHER',
    });

    return mapBackendMeetingToUI(created);
  },

  async deleteMeeting(id: string, explicitOrgId?: string): Promise<boolean> {
    const orgId = explicitOrgId || getActiveOrgId();
    if (!orgId) throw new Error('No active organization');

    await meetingApi.delete(orgId, id);
    return true;
  },
};
