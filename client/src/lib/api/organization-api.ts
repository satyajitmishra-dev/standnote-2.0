import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import {
  OrganizationResponse,
  UserOrganizationResponse,
  OrganizationMemberResponse,
  CreateOrganizationRequest,
  UpdateOrganizationRequest,
  OrganizationRole,
  PageResponse,
} from '../../types/api';

type RawOrganizationListItem = OrganizationResponse | UserOrganizationResponse;

function normalizeOrganization(item: RawOrganizationListItem): OrganizationResponse {
  if ('id' in item) {
    return item;
  }
  return {
    id: item.organizationId,
    name: item.name,
    slug: item.slug,
    createdAt: item.joinedAt ?? '',
    updatedAt: item.joinedAt ?? '',
    deleted: false,
    memberCount: 1,
  };
}

export const organizationApi = {
  async list(): Promise<OrganizationResponse[]> {
    const res = await axiosInstance.get<
      PageResponse<RawOrganizationListItem> | RawOrganizationListItem[]
    >(ENDPOINTS.ORGANIZATIONS.LIST);
    const items = Array.isArray(res.data)
      ? res.data
      : Array.isArray(res.data?.content)
        ? res.data.content
        : [];
    return items.map(normalizeOrganization);
  },

  async create(data: CreateOrganizationRequest): Promise<OrganizationResponse> {
    const res = await axiosInstance.post<OrganizationResponse>(
      ENDPOINTS.ORGANIZATIONS.CREATE,
      data
    );
    return res.data;
  },

  async get(id: string): Promise<OrganizationResponse> {
    const res = await axiosInstance.get<OrganizationResponse>(ENDPOINTS.ORGANIZATIONS.DETAIL(id));
    return res.data;
  },

  async update(id: string, data: UpdateOrganizationRequest): Promise<OrganizationResponse> {
    const res = await axiosInstance.patch<OrganizationResponse>(
      ENDPOINTS.ORGANIZATIONS.UPDATE(id),
      data
    );
    return res.data;
  },

  async delete(id: string): Promise<void> {
    await axiosInstance.delete(ENDPOINTS.ORGANIZATIONS.DELETE(id));
  },

  async listMembers(
    orgId: string,
    page = 0,
    size = 20
  ): Promise<PageResponse<OrganizationMemberResponse>> {
    const res = await axiosInstance.get<PageResponse<OrganizationMemberResponse>>(
      ENDPOINTS.ORGANIZATIONS.MEMBERS(orgId),
      {
        params: { page, size },
      }
    );
    return res.data;
  },

  async updateMemberRole(
    orgId: string,
    memberId: string,
    role: OrganizationRole
  ): Promise<OrganizationMemberResponse> {
    const res = await axiosInstance.patch<OrganizationMemberResponse>(
      ENDPOINTS.ORGANIZATIONS.UPDATE_MEMBER_ROLE(orgId, memberId),
      { role }
    );
    return res.data;
  },

  async removeMember(orgId: string, memberId: string): Promise<void> {
    await axiosInstance.delete(ENDPOINTS.ORGANIZATIONS.REMOVE_MEMBER(orgId, memberId));
  },

  async leave(orgId: string): Promise<void> {
    await axiosInstance.post(ENDPOINTS.ORGANIZATIONS.LEAVE(orgId));
  },
};

