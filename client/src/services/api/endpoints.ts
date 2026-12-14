/**
 * Authoritative StandNote REST API Endpoints
 * Maps 1:1 with Spring Boot Controllers in standnote-backend.
 */
export const ENDPOINTS = {
  AUTH: {
    REGISTER: '/auth/register',
    LOGIN: '/auth/login',
    REFRESH: '/auth/refresh',
    LOGOUT: '/auth/logout',
    ME: '/auth/me',
    VERIFY_OTP: '/auth/verify-email/otp',
    VERIFY_LINK: '/auth/verify-email/link',
    RESEND_VERIFICATION: '/auth/resend-verification',
  },

  ORGANIZATIONS: {
    LIST: '/organizations',
    CREATE: '/organizations',
    DETAIL: (orgId: string) => `/organizations/${orgId}`,
    UPDATE: (orgId: string) => `/organizations/${orgId}`,
    DELETE: (orgId: string) => `/organizations/${orgId}`,
    MEMBERS: (orgId: string) => `/organizations/${orgId}/members`,
    UPDATE_MEMBER_ROLE: (orgId: string, memberId: string) =>
      `/organizations/${orgId}/members/${memberId}/role`,
    REMOVE_MEMBER: (orgId: string, memberId: string) =>
      `/organizations/${orgId}/members/${memberId}`,
    LEAVE: (orgId: string) => `/organizations/${orgId}/leave`,
  },

  MEETINGS: {
    LIST: (orgId: string) => `/organizations/${orgId}/meetings`,
    CREATE: (orgId: string) => `/organizations/${orgId}/meetings`,
    DETAIL: (orgId: string, meetingId: string) =>
      `/organizations/${orgId}/meetings/${meetingId}`,
    UPDATE: (orgId: string, meetingId: string) =>
      `/organizations/${orgId}/meetings/${meetingId}`,
    UPDATE_STATUS: (orgId: string, meetingId: string) =>
      `/organizations/${orgId}/meetings/${meetingId}/status`,
    DELETE: (orgId: string, meetingId: string) =>
      `/organizations/${orgId}/meetings/${meetingId}`,
    SEARCH: (orgId: string) => `/organizations/${orgId}/meetings/search`,
  },

  RECORDINGS: {
    CREATE: (orgId: string, meetingId: string) =>
      `/organizations/${orgId}/meetings/${meetingId}/recordings`,
    LIST_BY_MEETING: (orgId: string, meetingId: string) =>
      `/organizations/${orgId}/meetings/${meetingId}/recordings`,
    DETAIL: (recordingId: string) => `/recordings/${recordingId}`,
    UPDATE_STATUS: (recordingId: string) => `/recordings/${recordingId}/status`,
    UPDATE_METADATA: (recordingId: string) =>
      `/recordings/${recordingId}/metadata`,
    HEARTBEAT: (recordingId: string) => `/recordings/${recordingId}/heartbeat`,
    STOP: (recordingId: string) => `/recordings/${recordingId}/stop`,
    CANCEL: (recordingId: string) => `/recordings/${recordingId}/cancel`,
    UPLOAD: (recordingId: string) => `/recordings/${recordingId}/upload`,
    AUDIO_ASSET: (recordingId: string) => `/recordings/${recordingId}/audio`,
    AUDIO_DOWNLOAD_URL: (recordingId: string) =>
      `/recordings/${recordingId}/audio/download-url`,
  },

  TRANSCRIPTIONS: {
    START: (recordingId: string) =>
      `/recordings/${recordingId}/transcriptions`,
    DETAIL: (transcriptionId: string) => `/transcriptions/${transcriptionId}`,
    BY_RECORDING: (recordingId: string) =>
      `/recordings/${recordingId}/transcriptions`,
    SEGMENTS: (transcriptionId: string) =>
      `/transcriptions/${transcriptionId}/segments`,
  },

  SUMMARIES: {
    GENERATE: (transcriptionId: string) =>
      `/transcriptions/${transcriptionId}/summaries`,
    DETAIL: (summaryId: string) => `/summaries/${summaryId}`,
    BY_MEETING: (meetingId: string) => `/meetings/${meetingId}/summary`,
    BY_TRANSCRIPTION: (transcriptionId: string) =>
      `/transcriptions/${transcriptionId}/summary`,
  },

  ACTION_ITEMS: {
    EXTRACT: (meetingId: string) =>
      `/meetings/${meetingId}/action-items/extract`,
    EXTRACTION_JOB: (jobId: string) =>
      `/action-items/extraction-jobs/${jobId}`,
    LIST_BY_MEETING: (meetingId: string) =>
      `/meetings/${meetingId}/action-items`,
    CREATE: (meetingId: string) => `/meetings/${meetingId}/action-items`,
    DETAIL: (id: string) => `/action-items/${id}`,
    UPDATE: (id: string) => `/action-items/${id}`,
    UPDATE_STATUS: (id: string) => `/action-items/${id}/status`,
    DELETE: (id: string) => `/action-items/${id}`,
  },

  DECISIONS: {
    LIST_BY_MEETING: (meetingId: string) => `/meetings/${meetingId}/decisions`,
    CREATE: (meetingId: string) => `/meetings/${meetingId}/decisions`,
    DETAIL: (id: string) => `/decisions/${id}`,
    UPDATE: (id: string) => `/decisions/${id}`,
    DELETE: (id: string) => `/decisions/${id}`,
  },

  OPEN_QUESTIONS: {
    LIST_BY_MEETING: (meetingId: string) =>
      `/meetings/${meetingId}/open-questions`,
    CREATE: (meetingId: string) => `/meetings/${meetingId}/open-questions`,
    DETAIL: (id: string) => `/open-questions/${id}`,
    UPDATE: (id: string) => `/open-questions/${id}`,
    DELETE: (id: string) => `/open-questions/${id}`,
  },

  DASHBOARD: {
    OVERVIEW: (orgId: string) =>
      `/organizations/${orgId}/dashboard/overview`,
    RECENT_MEETINGS: (orgId: string) =>
      `/organizations/${orgId}/dashboard/recent-meetings`,
    UPCOMING_MEETINGS: (orgId: string) =>
      `/organizations/${orgId}/dashboard/upcoming-meetings`,
    ACTION_ITEMS: (orgId: string) =>
      `/organizations/${orgId}/dashboard/action-items`,
    ACTIVITY: (orgId: string) =>
      `/organizations/${orgId}/dashboard/activity`,
    INSIGHTS: (orgId: string) =>
      `/organizations/${orgId}/dashboard/insights`,
  },

  PROCESSING: {
    STATUS: (meetingId: string) => `/meetings/${meetingId}/processing-status`,
    JOBS: (meetingId: string) => `/meetings/${meetingId}/processing-jobs`,
    RETRY: (meetingId: string) => `/meetings/${meetingId}/processing/retry`,
    CANCEL: (meetingId: string) => `/meetings/${meetingId}/processing/cancel`,
  },

  NOTIFICATIONS: {
    LIST: '/notifications',
    UNREAD_COUNT: '/notifications/unread-count',
    MARK_READ: (id: string) => `/notifications/${id}/read`,
    MARK_ALL_READ: '/notifications/read-all',
    DELETE: (id: string) => `/notifications/${id}`,
  },

  INVITATIONS: {
    LIST: (orgId: string) => `/organizations/${orgId}/invitations`,
    CREATE: (orgId: string) => `/organizations/${orgId}/invitations`,
    RESEND: (orgId: string, invitationId: string) =>
      `/organizations/${orgId}/invitations/${invitationId}/resend`,
    REVOKE: (orgId: string, invitationId: string) =>
      `/organizations/${orgId}/invitations/${invitationId}/revoke`,
    PREVIEW: '/invitations/preview',
    ACCEPT: '/invitations/accept',
    DECLINE: '/invitations/decline',
  },

  SUBSCRIPTIONS: {
    PLANS: '/subscriptions/plans',
    CURRENT: '/subscriptions/current',
    USAGE: '/subscriptions/usage',
    CHECKOUT: '/subscriptions/checkout',
    VERIFY_PAYMENT: '/subscriptions/verify-payment',
    PAYMENT_STATUS: (paymentId: string) => `/subscriptions/payment-status/${paymentId}`,
    CHANGE_PLAN: '/subscriptions/change-plan',
    CANCEL: '/subscriptions/cancel',
  },

  BILLING: {
    PAYMENTS: '/billing/payments',
    INVOICES: '/billing/invoices',
  },

  STORAGE: {
    USAGE: '/storage/usage',
    INITIATE_MULTIPART: (recordingId: string) => `/recordings/${recordingId}/uploads/initiate`,
    REFRESH_PARTS: (recordingId: string, uploadId: string) =>
      `/recordings/${recordingId}/uploads/${uploadId}/parts`,
    COMPLETE_MULTIPART: (recordingId: string, uploadId: string) =>
      `/recordings/${recordingId}/uploads/${uploadId}/complete`,
    ABORT_MULTIPART: (recordingId: string, uploadId: string) =>
      `/recordings/${recordingId}/uploads/${uploadId}/abort`,
    UPLOAD_STATUS: (recordingId: string, uploadId: string) =>
      `/recordings/${recordingId}/uploads/${uploadId}`,
  },
} as const;
