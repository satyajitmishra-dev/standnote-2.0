import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import {
  MeetingResponse,
  CreateMeetingRequest,
  UpdateMeetingRequest,
  BackendMeetingStatus,
  PageResponse,
} from '../../types/api';

export interface MeetingListFilters {
  page?: number;
  size?: number;
  status?: BackendMeetingStatus;
  search?: string;
  sortBy?: string;
  sortDirection?: 'ASC' | 'DESC';
}

export const meetingApi = {
  async list(
    orgId: string,
    filters?: MeetingListFilters,
    signal?: AbortSignal
  ): Promise<PageResponse<MeetingResponse>> {
    const res = await axiosInstance.get<PageResponse<MeetingResponse>>(
      ENDPOINTS.MEETINGS.LIST(orgId),
      {
        params: {
          page: filters?.page ?? 0,
          size: filters?.size ?? 50,
          status: filters?.status,
          search: filters?.search,
          sortBy: filters?.sortBy,
          sortDirection: filters?.sortDirection,
        },
        signal,
      }
    );
    return res.data;
  },

  async create(orgId: string, data: CreateMeetingRequest): Promise<MeetingResponse> {
    const res = await axiosInstance.post<MeetingResponse>(
      ENDPOINTS.MEETINGS.CREATE(orgId),
      data
    );
    return res.data;
  },

  async get(orgId: string, meetingId: string, signal?: AbortSignal): Promise<MeetingResponse> {
    const res = await axiosInstance.get<MeetingResponse>(
      ENDPOINTS.MEETINGS.DETAIL(orgId, meetingId),
      { signal }
    );
    return res.data;
  },

  async update(
    orgId: string,
    meetingId: string,
    data: UpdateMeetingRequest
  ): Promise<MeetingResponse> {
    const res = await axiosInstance.patch<MeetingResponse>(
      ENDPOINTS.MEETINGS.UPDATE(orgId, meetingId),
      data
    );
    return res.data;
  },

  async updateStatus(
    orgId: string,
    meetingId: string,
    status: BackendMeetingStatus
  ): Promise<MeetingResponse> {
    const res = await axiosInstance.patch<MeetingResponse>(
      ENDPOINTS.MEETINGS.UPDATE_STATUS(orgId, meetingId),
      { status }
    );
    return res.data;
  },

  async delete(orgId: string, meetingId: string): Promise<void> {
    await axiosInstance.delete(ENDPOINTS.MEETINGS.DELETE(orgId, meetingId));
  },

  async search(
    orgId: string,
    query: string,
    page = 0,
    size = 20
  ): Promise<PageResponse<MeetingResponse>> {
    const res = await axiosInstance.get<PageResponse<MeetingResponse>>(
      ENDPOINTS.MEETINGS.SEARCH(orgId),
      {
        params: { query, page, size },
      }
    );
    return res.data;
  },
};

