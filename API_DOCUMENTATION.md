# StandNote Backend — Complete REST API Documentation & Contract

This document serves as the authoritative API contract between the **StandNote Spring Boot Backend** (`standnote-backend`), the **Next.js/React Frontend** (`client`), and the **Chrome Extension (Manifest V3)**.

All endpoints adhere strictly to RESTful conventions, JSON payloads (except binary/multipart audio uploads), ISO-8601 UTC timestamps, and RFC 6750 Bearer JWT authentication.

---

## 1. Global Standards & Conventions

### Base URL
- **Local Development:** `http://localhost:8080/api/v1`
- **Production:** `https://api.standnote.tech/api/v1`

### Authentication Header
Protected endpoints require:
```http
Authorization: Bearer <access_token>
```

### Standard Error Response Format
All 4xx and 5xx responses produce a consistent JSON error schema:
```json
{
  "timestamp": "2026-11-05T12:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Detailed description of the validation or business rule failure",
  "path": "/api/v1/..."
}
```

For validation errors (`400 Bad Request` from `@Valid`), field-level errors are included:
```json
{
  "timestamp": "2026-11-05T12:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for one or more fields",
  "path": "/api/v1/auth/register",
  "fieldErrors": {
    "email": "must be a well-formed email address",
    "password": "size must be between 8 and 100"
  }
}
```

### Pagination Response Schema (`Page<T>`)
Endpoints that return paginated data conform to the standard Spring Data page format:
```json
{
  "content": [ ... ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "sort": { "sorted": true, "empty": false, "unsorted": false },
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "totalElements": 42,
  "totalPages": 3,
  "last": false,
  "size": 20,
  "number": 0,
  "numberOfElements": 20,
  "first": true,
  "empty": false
}
```

---

## 2. API Endpoint Inventory Table

| Module | Method | Endpoint | Brief Purpose | Auth | Role Required | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Auth** | POST | `/api/v1/auth/register` | Register new user account | None | Public | IMPLEMENTED |
| **Auth** | POST | `/api/v1/auth/login` | Authenticate with email & password | None | Public | IMPLEMENTED |
| **Auth** | POST | `/api/v1/auth/refresh` | Rotate refresh token & issue new access token | None | Public | IMPLEMENTED |
| **Auth** | POST | `/api/v1/auth/logout` | Revoke active refresh token | None | Public | IMPLEMENTED |
| **Auth** | GET | `/api/v1/auth/me` | Retrieve currently authenticated user profile | Bearer JWT | Authenticated | IMPLEMENTED |
| **Organization** | POST | `/api/v1/organizations` | Create workspace (creator becomes OWNER) | Bearer JWT | Authenticated | IMPLEMENTED |
| **Organization** | GET | `/api/v1/organizations` | List workspaces user belongs to | Bearer JWT | Authenticated | IMPLEMENTED |
| **Organization** | GET | `/api/v1/organizations/{id}` | Get workspace details & member stats | Bearer JWT | Member | IMPLEMENTED |
| **Organization** | PATCH | `/api/v1/organizations/{id}` | Update workspace name or slug | Bearer JWT | OWNER / ADMIN | IMPLEMENTED |
| **Organization** | DELETE | `/api/v1/organizations/{id}` | Soft-delete workspace | Bearer JWT | OWNER | IMPLEMENTED |
| **Org Members** | GET | `/api/v1/organizations/{id}/members` | List members and their roles | Bearer JWT | Member | IMPLEMENTED |
| **Org Members** | PATCH | `/api/v1/organizations/{id}/members/{mId}/role` | Update member role | Bearer JWT | OWNER / ADMIN | IMPLEMENTED |
| **Org Members** | DELETE | `/api/v1/organizations/{id}/members/{mId}` | Remove member from workspace | Bearer JWT | OWNER / ADMIN | IMPLEMENTED |
| **Org Members** | POST | `/api/v1/organizations/{id}/leave` | Voluntary departure from workspace | Bearer JWT | Non-last OWNER | IMPLEMENTED |
| **Meeting** | POST | `/api/v1/organizations/{id}/meetings` | Create meeting in workspace | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Meeting** | GET | `/api/v1/organizations/{id}/meetings` | List meetings with filters & pagination | Bearer JWT | Member | IMPLEMENTED |
| **Meeting** | GET | `/api/v1/organizations/{id}/meetings/{mId}` | Get meeting details | Bearer JWT | Member | IMPLEMENTED |
| **Meeting** | PATCH | `/api/v1/organizations/{id}/meetings/{mId}` | Update meeting metadata | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Meeting** | PATCH | `/api/v1/organizations/{id}/meetings/{mId}/status` | Transition meeting lifecycle | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Meeting** | DELETE | `/api/v1/organizations/{id}/meetings/{mId}` | Delete meeting | Bearer JWT | OWNER/ADMIN/Creator | IMPLEMENTED |
| **Recording** | POST | `/api/v1/organizations/{id}/meetings/{mId}/recordings` | Create recording session | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Recording** | GET | `/api/v1/organizations/{id}/meetings/{mId}/recordings` | List recordings for a meeting | Bearer JWT | Member | IMPLEMENTED |
| **Recording** | GET | `/api/v1/recordings/{rId}` | Get recording session details | Bearer JWT | Member | IMPLEMENTED |
| **Recording** | PATCH | `/api/v1/recordings/{rId}/start` | Transition recording to RECORDING | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Recording** | PATCH | `/api/v1/recordings/{rId}/stop` | Transition recording to STOPPED | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Recording** | PATCH | `/api/v1/recordings/{rId}/cancel` | Cancel recording session | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Recording** | PATCH | `/api/v1/recordings/{rId}/status` | Direct recording status update | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Storage** | POST | `/api/v1/recordings/{rId}/upload` | Upload audio binary (multipart/form-data) | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Storage** | GET | `/api/v1/recordings/{rId}/audio/download` | Generate pre-signed audio download URL | Bearer JWT | Member | IMPLEMENTED |
| **Storage** | DELETE | `/api/v1/recordings/{rId}/audio` | Delete audio asset from storage | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Transcription** | POST | `/api/v1/recordings/{rId}/transcriptions` | Initiate asynchronous STT transcription | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Transcription** | GET | `/api/v1/recordings/{rId}/transcriptions` | List transcription jobs for recording | Bearer JWT | Member | IMPLEMENTED |
| **Transcription** | GET | `/api/v1/transcriptions/{tId}` | Get transcription job & text | Bearer JWT | Member | IMPLEMENTED |
| **Transcription** | GET | `/api/v1/transcriptions/{tId}/segments` | Get time-aligned transcript segments | Bearer JWT | Member | IMPLEMENTED |
| **Transcription** | POST | `/api/v1/transcriptions/{tId}/retry` | Retry failed transcription | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Summary** | POST | `/api/v1/transcriptions/{tId}/summaries` | Generate Gemini AI structured summary | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Summary** | GET | `/api/v1/meetings/{mId}/summary` | Get latest active summary for meeting | Bearer JWT | Member | IMPLEMENTED |
| **Summary** | GET | `/api/v1/summaries/{sId}` | Get specific summary version | Bearer JWT | Member | IMPLEMENTED |
| **Summary** | POST | `/api/v1/summaries/{sId}/regenerate` | Regenerate summary with custom prompt | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Summary** | DELETE | `/api/v1/summaries/{sId}` | Delete summary | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Action Items** | POST | `/api/v1/meetings/{mId}/action-items/extract` | Trigger AI extraction of outcomes | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Action Items** | GET | `/api/v1/meetings/{mId}/action-items` | List meeting action items | Bearer JWT | Member | IMPLEMENTED |
| **Action Items** | PATCH | `/api/v1/action-items/{aId}` | Manually edit action item | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Action Items** | PATCH | `/api/v1/action-items/{aId}/status` | Update action item status | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Action Items** | DELETE | `/api/v1/action-items/{aId}` | Delete action item | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Decisions** | GET | `/api/v1/meetings/{mId}/decisions` | List extracted meeting decisions | Bearer JWT | Member | IMPLEMENTED |
| **Decisions** | PATCH | `/api/v1/decisions/{dId}` | Update decision text or context | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Decisions** | DELETE | `/api/v1/decisions/{dId}` | Delete decision | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Open Questions**| GET | `/api/v1/meetings/{mId}/open-questions` | List open questions for meeting | Bearer JWT | Member | IMPLEMENTED |
| **Open Questions**| PATCH | `/api/v1/open-questions/{qId}/resolve` | Mark question as RESOLVED | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Open Questions**| DELETE | `/api/v1/open-questions/{qId}` | Delete question | Bearer JWT | Non-VIEWER | IMPLEMENTED |
| **Dashboard** | GET | `/api/v1/organizations/{id}/dashboard/overview` | Organization high-level counters | Bearer JWT | Member | IMPLEMENTED |
| **Dashboard** | GET | `/api/v1/organizations/{id}/dashboard/recent-meetings` | Paginated recent meetings with AI flags | Bearer JWT | Member | IMPLEMENTED |
| **Dashboard** | GET | `/api/v1/organizations/{id}/dashboard/upcoming-meetings` | Paginated upcoming future meetings | Bearer JWT | Member | IMPLEMENTED |
| **Dashboard** | GET | `/api/v1/organizations/{id}/dashboard/action-items` | Action item dashboard with overdue filter | Bearer JWT | Member | IMPLEMENTED |
| **Dashboard** | GET | `/api/v1/organizations/{id}/dashboard/activity` | Time-bucketed meeting activity analytics | Bearer JWT | Member | IMPLEMENTED |
| **Dashboard** | GET | `/api/v1/organizations/{id}/dashboard/insights` | Organization completion & peak trends | Bearer JWT | Member | IMPLEMENTED |
| **Dashboard** | GET | `/api/v1/organizations/{id}/meetings/search` | Search meetings by title, platform, dates| Bearer JWT | Member | IMPLEMENTED |

---

## 3. Module Details & Request/Response Payloads

### 3.1 Authentication Module

#### `POST /api/v1/auth/register`
- **Purpose:** Create a new user account.
- **Request Body:**
```json
{
  "fullName": "Alice Analytics Lead",
  "email": "alice@standnote.tech",
  "password": "Password123!"
}
```
- **Response `201 Created`:**
```json
{
  "id": "98206fe9-db33-410f-a68e-086839ba39b0",
  "fullName": "Alice Analytics Lead",
  "email": "alice@standnote.tech",
  "status": "ACTIVE",
  "createdAt": "2026-11-05T12:00:00Z"
}
```

#### `POST /api/v1/auth/login`
- **Purpose:** Authenticate user and issue JWT token pair.
- **Request Body:**
```json
{
  "email": "alice@standnote.tech",
  "password": "Password123!"
}
```
- **Response `200 OK`:**
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIsIn...",
  "refreshToken": "63f81e3a-446a-4933-...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "98206fe9-db33-410f-a68e-086839ba39b0",
    "fullName": "Alice Analytics Lead",
    "email": "alice@standnote.tech",
    "status": "ACTIVE",
    "createdAt": "2026-11-05T12:00:00Z"
  }
}
```

#### `POST /api/v1/auth/refresh`
- **Purpose:** Exchange refresh token for fresh access token and rotated refresh token.
- **Request Body:**
```json
{
  "refreshToken": "63f81e3a-446a-4933-..."
}
```
- **Response `200 OK`:** Same structure as `POST /api/v1/auth/login`.

#### `POST /api/v1/auth/logout`
- **Purpose:** Invalidate refresh token.
- **Request Body:**
```json
{
  "refreshToken": "63f81e3a-446a-4933-..."
}
```
- **Response `200 OK`:**
```json
{
  "message": "Logged out successfully"
}
```

#### `GET /api/v1/auth/me`
- **Purpose:** Retrieve profile of token holder.
- **Response `200 OK`:** `UserResponseDto`.

---

### 3.2 Organization & Membership Module

#### `POST /api/v1/organizations`
- **Purpose:** Create a new workspace. Creator automatically becomes `OWNER`.
- **Request Body:**
```json
{
  "name": "Acme Engineering",
  "slug": "acme-engineering"
}
```
- **Response `201 Created`:**
```json
{
  "id": "72826ea9-0b3a-44d9-bd3e-aebd4e308143",
  "name": "Acme Engineering",
  "slug": "acme-engineering",
  "createdAt": "2026-11-05T12:00:00Z",
  "updatedAt": "2026-11-05T12:00:00Z"
}
```

#### `GET /api/v1/organizations`
- **Purpose:** List workspaces for the authenticated user with their respective roles.
- **Response `200 OK`:** `Page<UserOrganizationResponseDto>`
```json
{
  "content": [
    {
      "id": "72826ea9-0b3a-44d9-bd3e-aebd4e308143",
      "name": "Acme Engineering",
      "slug": "acme-engineering",
      "role": "OWNER",
      "createdAt": "2026-11-05T12:00:00Z"
    }
  ]
}
```

#### `GET /api/v1/organizations/{organizationId}/members`
- **Purpose:** List team members in the organization.
- **Response `200 OK`:** `Page<OrganizationMemberResponseDto>`
```json
{
  "content": [
    {
      "id": "90e21a4f-5612-4eb2-a67b-12d83765108a",
      "userId": "98206fe9-db33-410f-a68e-086839ba39b0",
      "fullName": "Alice Analytics Lead",
      "email": "alice@standnote.tech",
      "role": "OWNER",
      "createdAt": "2026-11-05T12:00:00Z"
    }
  ]
}
```

---

### 3.3 Meeting Management Module

#### `POST /api/v1/organizations/{organizationId}/meetings`
- **Purpose:** Schedule or create a meeting in a workspace.
- **Request Body:**
```json
{
  "title": "Sprint 43 Planning",
  "description": "Quarterly deliverable planning and database architecture review.",
  "meetingUrl": "https://meet.google.com/xyz-abcd-efg",
  "platform": "GOOGLE_MEET",
  "scheduledAt": "2026-11-06T10:00:00Z"
}
```
*(Platform values: `GOOGLE_MEET`, `ZOOM`, `MICROSOFT_TEAMS`, `OTHER`)*
- **Response `201 Created`:**
```json
{
  "id": "ff6a9eac-f1cd-47d6-9568-607a06d87662",
  "organizationId": "72826ea9-0b3a-44d9-bd3e-aebd4e308143",
  "title": "Sprint 43 Planning",
  "description": "Quarterly deliverable planning and database architecture review.",
  "meetingUrl": "https://meet.google.com/xyz-abcd-efg",
  "platform": "GOOGLE_MEET",
  "status": "SCHEDULED",
  "scheduledAt": "2026-11-06T10:00:00Z",
  "startedAt": null,
  "endedAt": null,
  "createdById": "98206fe9-db33-410f-a68e-086839ba39b0",
  "createdByName": "Alice Analytics Lead",
  "createdAt": "2026-11-05T12:00:00Z",
  "updatedAt": "2026-11-05T12:00:00Z"
}
```

#### `PATCH /api/v1/organizations/{organizationId}/meetings/{meetingId}/status`
- **Purpose:** Transition meeting lifecycle (`SCHEDULED` $\rightarrow$ `IN_PROGRESS` $\rightarrow$ `COMPLETED`).
- **Request Body:**
```json
{
  "status": "IN_PROGRESS"
}
```

---

### 3.4 Recording & Audio Storage Module

#### `POST /api/v1/organizations/{organizationId}/meetings/{meetingId}/recordings`
- **Purpose:** Initialize a recording session.
- **Response `201 Created`:**
```json
{
  "id": "b1a9e6fd-160a-4656-9c65-1ff61e339dbc",
  "meetingId": "ff6a9eac-f1cd-47d6-9568-607a06d87662",
  "organizationId": "72826ea9-0b3a-44d9-bd3e-aebd4e308143",
  "status": "CREATED",
  "startedAt": null,
  "stoppedAt": null,
  "durationSeconds": null,
  "fileName": null,
  "fileSizeBytes": null,
  "mimeType": null,
  "createdBy": {
    "id": "98206fe9-db33-410f-a68e-086839ba39b0",
    "fullName": "Alice Analytics Lead",
    "email": "alice@standnote.tech"
  },
  "createdAt": "2026-11-05T12:35:00Z",
  "updatedAt": "2026-11-05T12:35:00Z"
}
```

#### `POST /api/v1/recordings/{recordingId}/upload`
- **Purpose:** Upload binary audio recording (mp3, wav, webm, m4a).
- **Request Format:** `multipart/form-data`, file parameter name: `"file"`.
- **Response `201 Created`:**
```json
{
  "id": "528f142e-13c5-4b0c-99c0-67129f123abc",
  "recordingSessionId": "b1a9e6fd-160a-4656-9c65-1ff61e339dbc",
  "originalFileName": "meeting_audio.webm",
  "contentType": "audio/webm",
  "fileSizeBytes": 1420580,
  "uploadedAt": "2026-11-05T12:36:00Z",
  "storageProvider": "LOCAL"
}
```

---

### 3.5 Speech-to-Text Transcription Module

#### `POST /api/v1/recordings/{recordingId}/transcriptions`
- **Purpose:** Start speech-to-text processing (OpenAI Whisper / Mock fallback).
- **Request Body (optional):**
```json
{
  "language": "en",
  "prompt": "StandNote engineering vocabulary"
}
```
- **Response `202 Accepted`:**
```json
{
  "id": "c83d1bbe-19b4-4ae6-b16c-67049b741def",
  "recordingSessionId": "b1a9e6fd-160a-4656-9c65-1ff61e339dbc",
  "status": "PENDING",
  "provider": "OPENAI_WHISPER",
  "model": "whisper-1",
  "language": "en",
  "transcriptText": null,
  "durationSeconds": null,
  "createdAt": "2026-11-05T12:37:00Z"
}
```

#### `GET /api/v1/transcriptions/{transcriptionId}/segments`
- **Purpose:** Retrieve time-aligned sentence/phrase segments.
- **Response `200 OK`:** `Page<TranscriptSegmentResponseDto>`
```json
{
  "content": [
    {
      "id": "91a82bc1-1029-4321-8899-abcdef123456",
      "transcriptionId": "c83d1bbe-19b4-4ae6-b16c-67049b741def",
      "sequenceNumber": 1,
      "startTimeSeconds": 0.0,
      "endTimeSeconds": 4.5,
      "text": "Welcome everyone to today's architecture review."
    }
  ]
}
```

---

### 3.6 AI Meeting Summarization Module

#### `POST /api/v1/transcriptions/{transcriptionId}/summaries`
- **Purpose:** Trigger Google Gemini AI structured meeting note synthesis.
- **Response `202 Accepted`:**
```json
{
  "id": "38786619-77af-45c2-9203-1dd2f3c1a258",
  "meetingId": "ff6a9eac-f1cd-47d6-9568-607a06d87662",
  "transcriptionId": "c83d1bbe-19b4-4ae6-b16c-67049b741def",
  "version": 1,
  "isCurrent": true,
  "status": "PENDING",
  "provider": "GEMINI",
  "modelName": "gemini-2.5-flash",
  "executiveSummary": null,
  "structuredContent": null,
  "createdAt": "2026-11-05T12:38:00Z"
}
```

#### `GET /api/v1/meetings/{meetingId}/summary`
- **Purpose:** Retrieve current completed summary with structured content.
- **Response `200 OK`:**
```json
{
  "id": "38786619-77af-45c2-9203-1dd2f3c1a258",
  "meetingId": "ff6a9eac-f1cd-47d6-9568-607a06d87662",
  "version": 1,
  "status": "COMPLETED",
  "executiveSummary": "The team reviewed database migration strategy and finalized Phase 10 API endpoints.",
  "structuredContent": {
    "overview": "Comprehensive architecture sync covering performance projections and tenant isolation.",
    "keyTopics": [
      {
        "topic": "Modular Monolith Architecture",
        "summary": "Agreed to enforce single-responsibility packages without cross-boundary contamination.",
        "discussionPoints": ["DTO projections prevent N+1 queries", "PostgreSQL date_trunc handles time aggregation"]
      }
    ],
    "highlights": ["Zero compilation warnings under Java 25", "100% tenant isolation verified"],
    "decisions": ["Adopt NamedParameterJdbcTemplate for analytics aggregations"],
    "openQuestions": ["Should time-bucket analytics accept organization-specific timezone offsets?"],
    "conclusions": ["Ready for complete Next.js frontend integration."]
  }
}
```

---

### 3.7 Action Items, Decisions & Questions Module

#### `POST /api/v1/meetings/{meetingId}/action-items/extract`
- **Purpose:** Asynchronously extract tasks, owners, deadlines, and decisions from transcripts.
- **Response `202 Accepted`:**
```json
{
  "id": "9a732c69-9160-4a76-840c-d46ac507b7f2",
  "meetingId": "ff6a9eac-f1cd-47d6-9568-607a06d87662",
  "status": "PENDING",
  "startedAt": "2026-11-05T12:39:00Z"
}
```

#### `GET /api/v1/meetings/{meetingId}/action-items`
- **Purpose:** List action items with status, priority, and assignees.
- **Response `200 OK`:** `Page<ActionItemResponseDto>`

#### `PATCH /api/v1/action-items/{actionItemId}/status`
- **Purpose:** Update status (`OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`).
- **Request Body:**
```json
{
  "status": "COMPLETED"
}
```

---

### 3.8 Dashboard & Analytics Module

#### `GET /api/v1/organizations/{organizationId}/dashboard/overview`
- **Purpose:** Aggregate statistics for workspace dashboard cards.
- **Response `200 OK`:**
```json
{
  "totalMeetings": 12,
  "completedMeetings": 8,
  "scheduledMeetings": 4,
  "totalRecordings": 8,
  "completedTranscriptions": 8,
  "generatedSummaries": 8,
  "totalActionItems": 15,
  "pendingActionItems": 6,
  "completedActionItems": 9,
  "totalMeetingDurationSeconds": 14400
}
```

#### `GET /api/v1/organizations/{organizationId}/dashboard/activity`
- **Query Params:** `interval` (`day`, `week`, `month`), `startDate` (`YYYY-MM-DD`), `endDate` (`YYYY-MM-DD`).
- **Response `200 OK`:**
```json
[
  {
    "period": "2026-11-05",
    "meetingCount": 3,
    "completedMeetingCount": 1,
    "recordingCount": 1,
    "totalDurationSeconds": 1800
  }
]
```

#### `GET /api/v1/organizations/{organizationId}/dashboard/insights`
- **Purpose:** Organization performance metrics and peak meeting time patterns.
- **Response `200 OK`:**
```json
{
  "totalMeetings": 12,
  "completedMeetings": 8,
  "meetingCompletionRate": 66.67,
  "totalActionItems": 15,
  "completedActionItems": 9,
  "pendingActionItemCount": 6,
  "actionItemCompletionRate": 60.0,
  "averageMeetingDurationSeconds": 1800,
  "totalTranscriptions": 8,
  "completedTranscriptions": 8,
  "transcriptionCompletionRate": 100.0,
  "summaryGenerationRate": 100.0,
  "busiestDayOfWeek": "THURSDAY",
  "peakMeetingHour": 14
}
```

#### `GET /api/v1/organizations/{organizationId}/meetings/search`
- **Query Params:** `query` (title keyword), `status`, `platform`, `startDate`, `endDate`, `page`, `size`.
- **Response `200 OK`:** `Page<MeetingSearchResponseDto>`.



---

## 10. Durable AI Processing & Status APIs (Phase 12–13)

All endpoints below require `Authorization: Bearer <accessToken>` and verify organization membership via `TenantSecurityService`.

### Get Meeting Processing Status
- **Method & Path**: `GET /api/v1/meetings/{meetingId}/processing-status`
- **Roles**: `OWNER`, `ADMIN`, `MEMBER`, `VIEWER`
- **Response (`200 OK`)**:
```json
{
  "meetingId": "550e8400-e29b-41d4-a716-446655440000",
  "status": "TRANSCRIBING",
  "currentStage": "TRANSCRIBE_AUDIO",
  "completedStages": [],
  "failedStages": [],
  "retryAvailable": false,
  "partialReport": false,
  "lastErrorMessage": null
}
```

### List Processing Jobs for Meeting
- **Method & Path**: `GET /api/v1/meetings/{meetingId}/processing-jobs`
- **Roles**: `OWNER`, `ADMIN`, `MEMBER`, `VIEWER`
- **Response (`200 OK`)**: Array of `ProcessingJobResponseDto` (`id`, `meetingId`, `recordingSessionId`, `jobType`, `status`, `attemptCount`, `maxAttempts`, `availableAt`, `startedAt`, `completedAt`, `lastErrorCode`, `lastErrorMessage`).

### Retry Failed Processing Jobs
- **Method & Path**: `POST /api/v1/meetings/{meetingId}/processing/retry`
- **Roles**: `OWNER`, `ADMIN`, `MEMBER` (`403 Forbidden` for `VIEWER`)
- **Response (`200 OK`)**: Updated `MeetingProcessingStatusResponseDto` (`409 Conflict` if no failed jobs exist).

### Cancel Pending Processing Jobs
- **Method & Path**: `POST /api/v1/meetings/{meetingId}/processing/cancel`
- **Roles**: `OWNER`, `ADMIN`, `MEMBER` (`403 Forbidden` for `VIEWER`)
- **Response (`200 OK`)**: Updated `MeetingProcessingStatusResponseDto`.

---

## 11. In-App Notification APIs (Phase 12–13)

All endpoints below require `Authorization: Bearer <accessToken>` and scope notifications strictly to the authenticated JWT `sub` and organization membership.

- `GET /api/v1/notifications?unreadOnly=false&page=0&size=20` — Paginated `Page<NotificationResponseDto>`.
- `GET /api/v1/notifications/unread-count` — Returns `{"unreadCount": 2}`.
- `PATCH /api/v1/notifications/{notificationId}/read` — Idempotently marks a notification read and returns `NotificationResponseDto`.
- `PATCH /api/v1/notifications/read-all` — Marks all unread notifications read (`{"markedReadCount": 2}`).
- `DELETE /api/v1/notifications/{notificationId}` — Deletes a user-owned notification (`204 No Content`).
