import { MeetingPlatform } from '../types/meeting';
import { RecordingStateResponse } from '../types/messages';
import { RecordingStateSnapshot } from '../types/recording';

export async function getRecordingState(): Promise<RecordingStateSnapshot> {
  const response = (await chrome.runtime.sendMessage({
    type: 'GET_RECORDING_STATE',
  })) as RecordingStateResponse;
  return response.state;
}

export async function startTabRecording(params: {
  meetingTitle: string;
  meetingUrl: string;
  meetingCode: string | null;
  platform: MeetingPlatform;
  organizationId: string;
  includeMic: boolean;
}): Promise<RecordingStateResponse> {
  const [activeTab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (!activeTab?.id) {
    throw new Error('No active meeting tab found.');
  }

  const streamId = await new Promise<string>((resolve, reject) => {
    chrome.tabCapture.getMediaStreamId({ targetTabId: activeTab.id }, (id) => {
      if (chrome.runtime.lastError || !id) {
        reject(
          new Error(
            chrome.runtime.lastError?.message ||
              'StandNote needs audio capture permission to record this meeting.'
          )
        );
        return;
      }
      resolve(id);
    });
  });

  return (await chrome.runtime.sendMessage({
    type: 'START_RECORDING',
    payload: {
      tabId: activeTab.id,
      streamId,
      meetingTitle: params.meetingTitle,
      meetingUrl: params.meetingUrl,
      meetingCode: params.meetingCode,
      platform: params.platform,
      organizationId: params.organizationId,
      includeMic: params.includeMic,
    },
  })) as RecordingStateResponse;
}

export async function stopTabRecording(): Promise<RecordingStateResponse> {
  return (await chrome.runtime.sendMessage({
    type: 'STOP_RECORDING',
  })) as RecordingStateResponse;
}

export async function retryRecordingUpload(): Promise<RecordingStateResponse> {
  return (await chrome.runtime.sendMessage({
    type: 'RETRY_UPLOAD',
  })) as RecordingStateResponse;
}

export async function refreshProcessingStatus(): Promise<RecordingStateResponse> {
  return (await chrome.runtime.sendMessage({
    type: 'REFRESH_PROCESSING_STATUS',
  })) as RecordingStateResponse;
}

export async function resetRecordingState(): Promise<RecordingStateResponse> {
  return (await chrome.runtime.sendMessage({
    type: 'RESET_RECORDING_STATE',
  })) as RecordingStateResponse;
}
