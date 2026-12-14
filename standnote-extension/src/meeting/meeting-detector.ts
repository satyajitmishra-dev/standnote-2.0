import { GoogleMeetAdapter } from './google-meet-adapter';
import { DetectedMeeting } from '../types/meeting';
import { DetectMeetingResponse } from '../types/messages';

export async function detectActiveTabMeeting(): Promise<DetectedMeeting> {
  const [activeTab] = await chrome.tabs.query({ active: true, currentWindow: true });

  if (!activeTab?.id || !activeTab.url) {
    return {
      isSupported: false,
      platform: null,
      platformLabel: 'No active tab',
      meetingCode: null,
      title: '',
      url: '',
      inCallUiDetected: false,
    };
  }

  const tabFallback = GoogleMeetAdapter.detectFromTab(activeTab.url, activeTab.title);
  if (!tabFallback.isSupported) {
    return tabFallback;
  }

  try {
    const response = (await chrome.tabs.sendMessage(activeTab.id, {
      type: 'DETECT_MEETING',
    })) as DetectMeetingResponse | undefined;

    if (response?.ok && response.meeting) {
      return response.meeting;
    }
  } catch {
    // Content script may not be injected yet (e.g. tab opened before extension reload)
  }

  return tabFallback;
}
