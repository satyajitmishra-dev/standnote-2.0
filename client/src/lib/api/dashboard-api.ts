import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import {
  DashboardOverviewResponse,
  RecentMeetingResponse,
  UpcomingMeetingResponse,
  PendingActionItemResponse,
  ActivityItemResponse,
  DashboardInsightsResponse,
} from '../../types/api';

export const dashboardApi = {
  async getOverview(orgId: string): Promise<DashboardOverviewResponse> {
    const res = await axiosInstance.get<DashboardOverviewResponse>(
      ENDPOINTS.DASHBOARD.OVERVIEW(orgId)
    );
    return res.data;
  },

  async getRecentMeetings(orgId: string, limit = 5): Promise<RecentMeetingResponse[]> {
    const res = await axiosInstance.get<RecentMeetingResponse[]>(
      ENDPOINTS.DASHBOARD.RECENT_MEETINGS(orgId),
      {
        params: { limit },
      }
    );
    return res.data;
  },

  async getUpcomingMeetings(orgId: string, limit = 5): Promise<UpcomingMeetingResponse[]> {
    const res = await axiosInstance.get<UpcomingMeetingResponse[]>(
      ENDPOINTS.DASHBOARD.UPCOMING_MEETINGS(orgId),
      {
        params: { limit },
      }
    );
    return res.data;
  },

  async getActionItems(orgId: string, limit = 10): Promise<PendingActionItemResponse[]> {
    const res = await axiosInstance.get<PendingActionItemResponse[]>(
      ENDPOINTS.DASHBOARD.ACTION_ITEMS(orgId),
      {
        params: { limit },
      }
    );
    return res.data;
  },

  async getActivity(orgId: string, limit = 10): Promise<ActivityItemResponse[]> {
    const res = await axiosInstance.get<ActivityItemResponse[]>(
      ENDPOINTS.DASHBOARD.ACTIVITY(orgId),
      {
        params: { limit },
      }
    );
    return res.data;
  },

  async getInsights(orgId: string): Promise<DashboardInsightsResponse> {
    const res = await axiosInstance.get<DashboardInsightsResponse>(
      ENDPOINTS.DASHBOARD.INSIGHTS(orgId)
    );
    return res.data;
  },
};

