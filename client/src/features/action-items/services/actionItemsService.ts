import { actionItemApi } from '../../../lib/api/action-item-api';
import { dashboardApi } from '../../../lib/api/dashboard-api';
import { meetingApi } from '../../../lib/api/meeting-api';
import { ActionItem, ActionItemStatus, ActionItemPriority } from '../../../types/meeting';
import { BackendActionItemStatus, BackendActionItemPriority } from '../../../types/api';

function getActiveOrgId(): string {
  return localStorage.getItem('standnote_active_org') || '';
}

function mapBackendPriorityToUI(p?: string): ActionItemPriority {
  switch (p?.toUpperCase()) {
    case 'HIGH':
    case 'URGENT':
      return 'high';
    case 'LOW':
      return 'low';
    default:
      return 'medium';
  }
}

function mapUIPriorityToBackend(p?: string): BackendActionItemPriority {
  switch (p?.toLowerCase()) {
    case 'high':
      return 'HIGH';
    case 'low':
      return 'LOW';
    default:
      return 'MEDIUM';
  }
}

function mapBackendStatusToUI(s?: string): ActionItemStatus {
  switch (s?.toUpperCase()) {
    case 'COMPLETED':
      return 'completed';
    case 'IN_PROGRESS':
      return 'in_progress';
    case 'CANCELLED':
      return 'canceled';
    default:
      return 'pending';
  }
}

function mapUIStatusToBackend(s: ActionItemStatus): BackendActionItemStatus {
  switch (s) {
    case 'completed':
      return 'COMPLETED';
    case 'in_progress':
      return 'IN_PROGRESS';
    case 'canceled':
      return 'CANCELLED';
    default:
      return 'PENDING';
  }
}

export const actionItemsService = {
  async getActionItems(explicitOrgId?: string, signal?: AbortSignal): Promise<ActionItem[]> {
    const orgId = explicitOrgId || getActiveOrgId();
    if (!orgId) return [];

    try {
      const items = await dashboardApi.getActionItems(orgId, 25);
      return items.map((p): ActionItem => ({
        id: p.id,
        meetingId: p.meetingId,
        task: p.description,
        assigneeName: p.assigneeName || 'Team Member',
        priority: mapBackendPriorityToUI(p.priority),
        status: 'pending',
        dueDate: p.dueDate || new Date().toISOString(),
        createdAt: new Date().toISOString(),
      }));
    } catch (_error: any) {
      return [];
    }
  },

  async updateStatus(id: string, status: ActionItemStatus): Promise<ActionItem> {
    const backendStatus = mapUIStatusToBackend(status);
    const updated = await actionItemApi.updateStatus(id, backendStatus);
    return {
      id: updated.id,
      meetingId: updated.meetingId,
      task: updated.description,
      assigneeName: updated.assigneeName || 'Team Member',
      priority: mapBackendPriorityToUI(updated.priority),
      status: mapBackendStatusToUI(updated.status),
      dueDate: updated.dueDate || new Date().toISOString(),
      createdAt: updated.createdAt,
    };
  },

  async createActionItem(item: Partial<ActionItem>): Promise<ActionItem> {
    let meetingId = item.meetingId;
    if (!meetingId) {
      const orgId = getActiveOrgId();
      if (orgId) {
        try {
          const page = await meetingApi.list(orgId, { page: 0, size: 1 });
          if (page.content.length > 0) {
            meetingId = page.content[0].id;
          }
        } catch (_e) {
          // Fall through
        }
      }
    }

    if (!meetingId) {
      throw new Error('Action item must be associated with a valid meeting. Please create or select a meeting first.');
    }

    const created = await actionItemApi.create(meetingId, {
      description: item.task || 'New deliverable',
      priority: mapUIPriorityToBackend(item.priority),
      dueDate: item.dueDate || null,
    });

    return {
      id: created.id,
      meetingId: created.meetingId,
      task: created.description,
      assigneeName: created.assigneeName || 'Team Member',
      priority: mapBackendPriorityToUI(created.priority),
      status: mapBackendStatusToUI(created.status),
      dueDate: created.dueDate || new Date().toISOString(),
      createdAt: created.createdAt,
    };
  },
};
