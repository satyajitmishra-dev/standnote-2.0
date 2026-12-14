import { meetingApi } from '../../../lib/api/meeting-api';
import { recordingApi } from '../../../lib/api/recording-api';

export interface UploadOptions {
  file: File;
  title: string;
  type: string;
  orgId?: string;
  onProgress?: (percent: number) => void;
  signal?: AbortSignal;
}

export const uploadService = {
  validateFile(file: File): { isValid: boolean; error?: string } {
    const allowedExtensions = ['mp3', 'wav', 'm4a', 'mp4', 'ogg', 'webm'];
    const maxSizeBytes = 5_000_000_000; // 5 GB Summit ceiling; exact plan limit enforced by backend

    const ext = file.name.split('.').pop()?.toLowerCase();
    if (!ext || !allowedExtensions.includes(ext)) {
      return {
        isValid: false,
        error: `Unsupported file format (.${ext || 'unknown'}). Supported formats: ${allowedExtensions.join(', ')}`,
      };
    }

    if (file.size > maxSizeBytes) {
      return {
        isValid: false,
        error: `File size exceeds the maximum 5 GB limit (${(file.size / (1024 * 1024 * 1024)).toFixed(2)} GB).`,
      };
    }

    return { isValid: true };
  },

  async uploadRecording(options: UploadOptions): Promise<{ meetingId: string; title: string }> {
    const { file, title, type, onProgress, signal } = options;

    const validation = this.validateFile(file);
    if (!validation.isValid) {
      throw new Error(validation.error);
    }

    const orgId = options.orgId || localStorage.getItem('standnote_active_org');
    if (!orgId) {
      throw new Error('No active organization selected. Please select a workspace.');
    }

    // Step 1: Create Meeting in backend
    const meeting = await meetingApi.create(orgId, {
      title: (title || file.name.replace(/\.[^/.]+$/, '')).slice(0, 255),
      description: `Uploaded audio session (${type})`,
      platform: 'OTHER',
    });

    // Step 2: Create RecordingSession for this meeting
    const recording = await recordingApi.create(orgId, meeting.id, {
      source: 'FILE_UPLOAD',
    });

    // Step 3: Upload audio (direct-to-R2 multipart for >200MB, single backend stream for smaller files)
    if (file.size > 200 * 1024 * 1024) {
      await recordingApi.uploadAudioMultipart(recording.id, file, onProgress, signal);
    } else {
      await recordingApi.uploadAudio(recording.id, file, onProgress, signal);
    }

    // Step 4: Advance meeting lifecycle: SCHEDULED -> IN_PROGRESS -> COMPLETED
    try {
      await meetingApi.updateStatus(orgId, meeting.id, 'IN_PROGRESS');
      await meetingApi.updateStatus(orgId, meeting.id, 'COMPLETED');
    } catch (_statusErr) {
      // Best-effort status transition
    }

    return {
      meetingId: meeting.id,
      title: meeting.title,
    };
  },
};
