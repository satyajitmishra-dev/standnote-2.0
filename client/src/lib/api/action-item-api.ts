import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import {
  ActionItemResponse,
  CreateActionItemRequest,
  UpdateActionItemRequest,
  BackendActionItemStatus,
  MeetingDecisionResponse,
  CreateDecisionRequest,
  OpenQuestionResponse,
  CreateOpenQuestionRequest,
  UpdateOpenQuestionRequest,
  ActionExtractionJobResponse,
  PageResponse,
} from '../../types/api';

export const actionItemApi = {
  async extract(meetingId: string): Promise<ActionExtractionJobResponse> {
    const res = await axiosInstance.post<ActionExtractionJobResponse>(
      ENDPOINTS.ACTION_ITEMS.EXTRACT(meetingId)
    );
    return res.data;
  },

  async getExtractionJob(jobId: string): Promise<ActionExtractionJobResponse> {
    const res = await axiosInstance.get<ActionExtractionJobResponse>(
      ENDPOINTS.ACTION_ITEMS.EXTRACTION_JOB(jobId)
    );
    return res.data;
  },

  async list(meetingId: string): Promise<ActionItemResponse[]> {
    const res = await axiosInstance.get<PageResponse<ActionItemResponse> | ActionItemResponse[]>(
      ENDPOINTS.ACTION_ITEMS.LIST_BY_MEETING(meetingId),
      { params: { page: 0, size: 100 } }
    );
    if (Array.isArray(res.data)) {
      return res.data;
    }
    return Array.isArray(res.data?.content) ? res.data.content : [];
  },

  async create(meetingId: string, data: CreateActionItemRequest): Promise<ActionItemResponse> {
    const res = await axiosInstance.post<ActionItemResponse>(
      ENDPOINTS.ACTION_ITEMS.CREATE(meetingId),
      data
    );
    return res.data;
  },

  async get(id: string): Promise<ActionItemResponse> {
    const res = await axiosInstance.get<ActionItemResponse>(ENDPOINTS.ACTION_ITEMS.DETAIL(id));
    return res.data;
  },

  async update(id: string, data: UpdateActionItemRequest): Promise<ActionItemResponse> {
    const res = await axiosInstance.patch<ActionItemResponse>(
      ENDPOINTS.ACTION_ITEMS.UPDATE(id),
      data
    );
    return res.data;
  },

  async updateStatus(
    id: string,
    status: BackendActionItemStatus
  ): Promise<ActionItemResponse> {
    const res = await axiosInstance.patch<ActionItemResponse>(
      ENDPOINTS.ACTION_ITEMS.UPDATE_STATUS(id),
      { status }
    );
    return res.data;
  },

  async delete(id: string): Promise<void> {
    await axiosInstance.delete(ENDPOINTS.ACTION_ITEMS.DELETE(id));
  },

  // Decisions
  async listDecisions(meetingId: string): Promise<MeetingDecisionResponse[]> {
    const res = await axiosInstance.get<MeetingDecisionResponse[]>(
      ENDPOINTS.DECISIONS.LIST_BY_MEETING(meetingId)
    );
    return res.data;
  },

  async createDecision(
    meetingId: string,
    data: CreateDecisionRequest
  ): Promise<MeetingDecisionResponse> {
    const res = await axiosInstance.post<MeetingDecisionResponse>(
      ENDPOINTS.DECISIONS.CREATE(meetingId),
      data
    );
    return res.data;
  },

  async deleteDecision(id: string): Promise<void> {
    await axiosInstance.delete(ENDPOINTS.DECISIONS.DELETE(id));
  },

  // Open Questions
  async listQuestions(meetingId: string): Promise<OpenQuestionResponse[]> {
    const res = await axiosInstance.get<OpenQuestionResponse[]>(
      ENDPOINTS.OPEN_QUESTIONS.LIST_BY_MEETING(meetingId)
    );
    return res.data;
  },

  async createQuestion(
    meetingId: string,
    data: CreateOpenQuestionRequest
  ): Promise<OpenQuestionResponse> {
    const res = await axiosInstance.post<OpenQuestionResponse>(
      ENDPOINTS.OPEN_QUESTIONS.CREATE(meetingId),
      data
    );
    return res.data;
  },

  async updateQuestion(
    id: string,
    data: UpdateOpenQuestionRequest
  ): Promise<OpenQuestionResponse> {
    const res = await axiosInstance.patch<OpenQuestionResponse>(
      ENDPOINTS.OPEN_QUESTIONS.UPDATE(id),
      data
    );
    return res.data;
  },

  async deleteQuestion(id: string): Promise<void> {
    await axiosInstance.delete(ENDPOINTS.OPEN_QUESTIONS.DELETE(id));
  },
};

