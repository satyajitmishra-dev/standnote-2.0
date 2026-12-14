import { GoogleMeetAdapter } from '../meeting/google-meet-adapter';
import { DetectMeetingResponse, ExtensionMessage } from '../types/messages';

const LEAVE_BUTTON_SELECTOR =
  'button[aria-label*="Leave call" i], button[data-tooltip*="Leave call" i]';

let lastNotifiedMeetingCode: string | null = null;

function notifyMeetingEnded(reason: string): void {
  const meetingCode = GoogleMeetAdapter.extractMeetingCode(window.location.href);
  if (lastNotifiedMeetingCode && lastNotifiedMeetingCode === meetingCode) {
    return;
  }
  lastNotifiedMeetingCode = meetingCode ?? '__ended__';

  void chrome.runtime
    .sendMessage({
      type: 'MEETING_ENDED',
      payload: { reason, meetingCode },
    } satisfies ExtensionMessage)
    .catch(() => undefined);
}

function hasMeetingEndedBanner(): boolean {
  // Fragile best-effort heuristic: Google Meet renders a post-call heading when the user leaves.
  const headings = document.querySelectorAll('h1, h2, [role="heading"]');
  for (const el of headings) {
    const text = (el.textContent ?? '').toLowerCase();
    if (
      text.includes('you left the meeting') ||
      text.includes("you've left the call") ||
      text.includes('return to home screen')
    ) {
      return true;
    }
  }
  return false;
}

// Reset per-meeting notification guard when URL changes to a new meeting code.
let observedUrl = window.location.href;
const observer = new MutationObserver(() => {
  if (window.location.href !== observedUrl) {
    const prevCode = GoogleMeetAdapter.extractMeetingCode(observedUrl);
    observedUrl = window.location.href;
    const nextCode = GoogleMeetAdapter.extractMeetingCode(observedUrl);
    if (prevCode && prevCode !== nextCode) {
      notifyMeetingEnded('Navigated away from Google Meet.');
      return;
    }
    if (nextCode) {
      lastNotifiedMeetingCode = null;
    }
  }

  if (hasMeetingEndedBanner()) {
    notifyMeetingEnded('Google Meet session ended.');
  }
});

if (document.body) {
  observer.observe(document.body, { childList: true, subtree: true });
}

// Observe explicit Leave-call button clicks (capture phase so we catch it before DOM teardown).
document.addEventListener(
  'click',
  (event) => {
    const target = event.target as Element | null;
    const leaveBtn = target?.closest?.(LEAVE_BUTTON_SELECTOR);
    if (leaveBtn) {
      notifyMeetingEnded('Left Google Meet call.');
    }
  },
  true
);

// Observe page unload / navigation away from the meeting tab.
window.addEventListener('pagehide', () => {
  if (GoogleMeetAdapter.isSessionUrl(window.location.href)) {
    notifyMeetingEnded('Google Meet page closed or navigated away.');
  }
});

chrome.runtime.onMessage.addListener(
  (
    message: ExtensionMessage,
    sender: chrome.runtime.MessageSender,
    sendResponse: (response: DetectMeetingResponse) => void
  ) => {
    if (sender.id !== chrome.runtime.id) {
      return false;
    }

    if (message?.type === 'DETECT_MEETING') {
      const meeting = GoogleMeetAdapter.detectFromDocument();
      sendResponse({ ok: true, meeting });
      return false;
    }

    return false;
  }
);
