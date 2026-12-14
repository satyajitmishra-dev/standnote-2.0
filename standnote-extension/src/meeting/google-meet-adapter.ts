import { DetectedMeeting } from '../types/meeting';

const GOOGLE_MEET_HOST = 'meet.google.com';
const MEETING_CODE_REGEX = /^\/([a-z]{3}-[a-z]{4}-[a-z]{3})(?:\/|$)/i;

/**
 * GoogleMeetAdapter encapsulates URL validation and best-effort DOM metadata
 * extraction for Google Meet.
 *
 * Note: URL and DOM heuristics cannot guarantee that a meeting has started or
 * ended; users always confirm metadata and explicitly start recording.
 */
export const GoogleMeetAdapter = {
  extractMeetingCode(urlString: string): string | null {
    try {
      const url = new URL(urlString);
      if (url.hostname !== GOOGLE_MEET_HOST) {
        return null;
      }
      const match = url.pathname.match(MEETING_CODE_REGEX);
      return match ? match[1].toLowerCase() : null;
    } catch {
      return null;
    }
  },

  isSessionUrl(urlString: string): boolean {
    return this.extractMeetingCode(urlString) !== null;
  },

  deriveTitle(rawTitle: string | undefined, meetingCode: string): string {
    const cleaned = (rawTitle ?? '')
      .replace(/^Meet\s*[–—-]\s*/i, '')
      .replace(/\s*[–—-]\s*Google Meet$/i, '')
      .trim();

    if (!cleaned || cleaned.toLowerCase() === meetingCode.toLowerCase() || cleaned === 'Meet') {
      return `Google Meet (${meetingCode})`;
    }
    return cleaned;
  },

  /**
   * Runs inside the Google Meet content script to extract DOM metadata.
   * Selectors below are undocumented Google Meet UI attributes and are
   * intentionally treated as best-effort, non-authoritative hints.
   */
  detectFromDocument(): DetectedMeeting {
    const url = window.location.href;
    const meetingCode = this.extractMeetingCode(url);

    if (!meetingCode) {
      return {
        isSupported: false,
        platform: null,
        platformLabel: 'Unsupported page',
        meetingCode: null,
        title: '',
        url,
        inCallUiDetected: false,
      };
    }

    // Fragile best-effort selector: Google Meet sometimes sets data-meeting-title
    const domTitleEl = document.querySelector<HTMLElement>('[data-meeting-title]');
    const domTitle = domTitleEl?.getAttribute('data-meeting-title') ?? domTitleEl?.textContent ?? '';
    const title = this.deriveTitle(domTitle || document.title, meetingCode);

    // Fragile best-effort selector: presence of a Leave call button suggests active call UI
    const leaveButton = document.querySelector(
      'button[aria-label*="Leave call" i], button[data-tooltip*="Leave call" i]'
    );

    return {
      isSupported: true,
      platform: 'GOOGLE_MEET',
      platformLabel: 'Google Meet',
      meetingCode,
      title,
      url,
      inCallUiDetected: Boolean(leaveButton),
    };
  },

  detectFromTab(url: string, tabTitle?: string): DetectedMeeting {
    const meetingCode = this.extractMeetingCode(url);
    if (!meetingCode) {
      return {
        isSupported: false,
        platform: null,
        platformLabel: 'Unsupported page',
        meetingCode: null,
        title: '',
        url,
        inCallUiDetected: false,
      };
    }

    return {
      isSupported: true,
      platform: 'GOOGLE_MEET',
      platformLabel: 'Google Meet',
      meetingCode,
      title: this.deriveTitle(tabTitle, meetingCode),
      url,
      inCallUiDetected: false,
    };
  },
};
