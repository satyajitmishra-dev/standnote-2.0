import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import { PageResponse } from '../../types/api';

export type NotificationType =
  | 'MEETING_PROCESSING_COMPLETED'
  | 'MEETING_PROCESSING_FAILED'
  | 'TRANSCRIPTION_FAILED'
  | 'SUMMARY_GENERATION_FAILED'
  | 'ACTION_ITEMS_READY';

export interface NotificationItem {
  id: string;
  organizationId: string;
  meetingId: string | null;
  type: NotificationType;
  title: string;
  message: string;
  readAt: string | null;
  createdAt: string;
}

export const notificationApi = {
  async list(
    unreadOnly = false,
    page = 0,
    size = 15,
    signal?: AbortSignal
  ): Promise<PageResponse<NotificationItem>> {
    const res = await axiosInstance.get<PageResponse<NotificationItem>>(
      ENDPOINTS.NOTIFICATIONS.LIST,
      { params: { unreadOnly, page, size }, signal }
    );
    return res.data;
  },

  async getUnreadCount(signal?: AbortSignal): Promise<number> {
    const res = await axiosInstance.get<{ unreadCount: number }>(
      ENDPOINTS.NOTIFICATIONS.UNREAD_COUNT,
      { signal }
    );
    return res.data.unreadCount ?? 0;
  },

  async markAsRead(id: string): Promise<NotificationItem> {
    const res = await axiosInstance.patch<NotificationItem>(
      ENDPOINTS.NOTIFICATIONS.MARK_READ(id)
    );
    return res.data;
  },

  async markAllAsRead(): Promise<void> {
    await axiosInstance.patch(ENDPOINTS.NOTIFICATIONS.MARK_ALL_READ);
  },
};
