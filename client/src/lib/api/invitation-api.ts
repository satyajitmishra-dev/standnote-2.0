import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import { OrganizationRole, PageResponse } from '../../types/api';

export type InvitationStatus = 'PENDING' | 'ACCEPTED' | 'DECLINED' | 'EXPIRED' | 'REVOKED';

export interface OrganizationInvitationResponse {
  id: string;
  organizationId: string;
  email: string;
  role: OrganizationRole;
  status: InvitationStatus;
  emailStatus: string;
  invitedByName?: string | null;
  expiresAt: string;
  lastSentAt?: string | null;
  createdAt: string;
}

export interface InvitationPreviewResponse {
  organizationName: string;
  inviterName: string;
  role: OrganizationRole;
  status: InvitationStatus;
  expiresAt: string;
  expired: boolean;
}

export interface InvitationActionResponse {
  organizationId: string;
  organizationName: string;
  role: OrganizationRole;
  status: InvitationStatus;
}

export const invitationApi = {
  async create(
    orgId: string,
    email: string,
    role: OrganizationRole
  ): Promise<{ success: boolean; message: string; data: OrganizationInvitationResponse }> {
    const res = await axiosInstance.post<{
      success: boolean;
      message: string;
      data: OrganizationInvitationResponse;
    }>(ENDPOINTS.INVITATIONS.CREATE(orgId), { email, role });
    return res.data;
  },

  async list(
    orgId: string,
    status?: InvitationStatus,
    page = 0,
    size = 20
  ): Promise<PageResponse<OrganizationInvitationResponse>> {
    const res = await axiosInstance.get<PageResponse<OrganizationInvitationResponse>>(
      ENDPOINTS.INVITATIONS.LIST(orgId),
      { params: { ...(status ? { status } : {}), page, size } }
    );
    return res.data;
  },

  async resend(orgId: string, invitationId: string): Promise<OrganizationInvitationResponse> {
    const res = await axiosInstance.post<OrganizationInvitationResponse>(
      ENDPOINTS.INVITATIONS.RESEND(orgId, invitationId)
    );
    return res.data;
  },

  async revoke(orgId: string, invitationId: string): Promise<OrganizationInvitationResponse> {
    const res = await axiosInstance.post<OrganizationInvitationResponse>(
      ENDPOINTS.INVITATIONS.REVOKE(orgId, invitationId)
    );
    return res.data;
  },

  async preview(token: string): Promise<InvitationPreviewResponse> {
    const res = await axiosInstance.post<InvitationPreviewResponse>(
      ENDPOINTS.INVITATIONS.PREVIEW,
      { token }
    );
    return res.data;
  },

  async accept(
    token: string
  ): Promise<{ success: boolean; message: string; data: InvitationActionResponse }> {
    const res = await axiosInstance.post<{
      success: boolean;
      message: string;
      data: InvitationActionResponse;
    }>(ENDPOINTS.INVITATIONS.ACCEPT, { token });
    return res.data;
  },

  async decline(
    token: string
  ): Promise<{ success: boolean; message: string; data: InvitationActionResponse }> {
    const res = await axiosInstance.post<{
      success: boolean;
      message: string;
      data: InvitationActionResponse;
    }>(ENDPOINTS.INVITATIONS.DECLINE, { token });
    return res.data;
  },
};
