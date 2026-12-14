import React, { useState, useEffect, useCallback } from 'react';
import { useAppSelector } from '../../../app/hooks';
import { organizationApi } from '../../../lib/api/organization-api';
import { invitationApi, OrganizationInvitationResponse } from '../../../lib/api/invitation-api';
import { OrganizationMemberResponse, OrganizationRole } from '../../../types/api';
import {
  Users,
  UserPlus,
  Check,
  AlertCircle,
  Building2,
  Trash2,
  Shield,
  Loader2,
  Edit2,
} from 'lucide-react';

export const OrganizationPage: React.FC = () => {
  const { user, organizations, activeOrgId } = useAppSelector((state) => state.auth);

  const [members, setMembers] = useState<OrganizationMemberResponse[]>([]);
  const [loadingMembers, setLoadingMembers] = useState(false);
  const [membersError, setMembersError] = useState<string | null>(null);

  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<OrganizationRole>('MEMBER');
  const [inviteSuccess, setInviteSuccess] = useState<string | null>(null);
  const [inviteError, setInviteError] = useState<string | null>(null);
  const [isSendingInvite, setIsSendingInvite] = useState(false);

  const [invitations, setInvitations] = useState<OrganizationInvitationResponse[]>([]);
  const [loadingInvitations, setLoadingInvitations] = useState(false);
  const [invitationActionId, setInvitationActionId] = useState<string | null>(null);

  const [editingOrgName, setEditingOrgName] = useState(false);
  const [orgNameInput, setOrgNameInput] = useState('');
  const [isUpdatingOrg, setIsUpdatingOrg] = useState(false);
  const [orgUpdateSuccess, setOrgUpdateSuccess] = useState(false);

  const activeOrg = organizations.find((o) => o.id === activeOrgId) || organizations[0];
  const isOwnerOrAdmin = user?.role === 'OWNER' || user?.role === 'ADMIN';

  const loadMembers = useCallback(async () => {
    if (!activeOrg?.id) return;
    setLoadingMembers(true);
    setMembersError(null);
    try {
      const page = await organizationApi.listMembers(activeOrg.id, 0, 50);
      setMembers(page.content);
    } catch (err: any) {
      setMembersError(err?.message || 'Failed to load organization members');
    } finally {
      setLoadingMembers(false);
    }
  }, [activeOrg?.id]);

  const loadInvitations = useCallback(async () => {
    if (!activeOrg?.id || !isOwnerOrAdmin) {
      setInvitations([]);
      return;
    }
    setLoadingInvitations(true);
    try {
      const data = await invitationApi.list(activeOrg.id, undefined, 0, 20);
      setInvitations(data.content || []);
    } catch {
      // Keep UI usable even if invitation list fails transiently
    } finally {
      setLoadingInvitations(false);
    }
  }, [activeOrg?.id, isOwnerOrAdmin]);

  useEffect(() => {
    loadMembers();
    loadInvitations();
    if (activeOrg) {
      setOrgNameInput(activeOrg.name);
    }
  }, [loadMembers, loadInvitations, activeOrg]);

  const handleUpdateOrgName = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeOrg?.id || !orgNameInput.trim()) return;
    setIsUpdatingOrg(true);
    try {
      await organizationApi.update(activeOrg.id, { name: orgNameInput.trim() });
      setOrgUpdateSuccess(true);
      setEditingOrgName(false);
      setTimeout(() => setOrgUpdateSuccess(false), 3000);
    } catch (err: any) {
      setMembersError(err?.message || 'Failed to update organization name');
    } finally {
      setIsUpdatingOrg(false);
    }
  };

  const handleRoleChange = async (memberId: string, newRole: OrganizationRole) => {
    if (!activeOrg?.id) return;
    try {
      await organizationApi.updateMemberRole(activeOrg.id, memberId, newRole);
      await loadMembers();
    } catch (err: any) {
      setMembersError(err?.message || 'Failed to update member role');
    }
  };

  const handleRemoveMember = async (memberId: string) => {
    if (!activeOrg?.id) return;
    if (!confirm('Are you sure you want to remove this member?')) return;
    try {
      await organizationApi.removeMember(activeOrg.id, memberId);
      await loadMembers();
    } catch (err: any) {
      setMembersError(err?.message || 'Failed to remove member');
    }
  };

  const handleSendInvite = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!inviteEmail.trim() || !activeOrg?.id || isSendingInvite) return;
    setInviteError(null);
    setInviteSuccess(null);
    setIsSendingInvite(true);
    try {
      const res = await invitationApi.create(
        activeOrg.id,
        inviteEmail.trim(),
        inviteRole
      );
      setInviteSuccess(
        `Invitation sent to ${res.data.email} (${res.data.role}).`
      );
      setInviteEmail('');
      await loadInvitations();
      setTimeout(() => setInviteSuccess(null), 5000);
    } catch (err: any) {
      setInviteError(err?.message || 'Invitation failed');
    } finally {
      setIsSendingInvite(false);
    }
  };

  const handleResendInvite = async (invitationId: string) => {
    if (!activeOrg?.id || invitationActionId) return;
    setInviteError(null);
    setInvitationActionId(invitationId);
    try {
      const updated = await invitationApi.resend(activeOrg.id, invitationId);
      setInviteSuccess(`Invitation resent to ${updated.email}.`);
      await loadInvitations();
      setTimeout(() => setInviteSuccess(null), 4000);
    } catch (err: any) {
      setInviteError(err?.message || 'Failed to resend invitation');
    } finally {
      setInvitationActionId(null);
    }
  };

  const handleRevokeInvite = async (invitationId: string) => {
    if (!activeOrg?.id || invitationActionId) return;
    if (!confirm('Revoke this organization invitation?')) return;
    setInviteError(null);
    setInvitationActionId(invitationId);
    try {
      await invitationApi.revoke(activeOrg.id, invitationId);
      await loadInvitations();
    } catch (err: any) {
      setInviteError(err?.message || 'Failed to revoke invitation');
    } finally {
      setInvitationActionId(null);
    }
  };

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header */}
      <div className="pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div className="flex items-center gap-2 mb-2">
          <span className="px-2.5 py-0.5 rounded-full bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] font-mono text-[11px] font-semibold border border-[#0084FF]/20">
            {user?.role || 'MEMBER'} PRIVILEGED
          </span>
          <span aria-hidden="true" className="text-slate-300 dark:text-slate-700">·</span>
          <span className="text-xs text-slate-500 dark:text-slate-400 font-medium flex items-center gap-1">
            <Building2 className="w-3.5 h-3.5" />
            {activeOrg?.name}
          </span>
        </div>

        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
              Organization Administration & Team Members
            </h1>
            <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 mt-1">
              Manage member roles, tenant configuration, and multi-tenant access control
            </p>
          </div>

          {isOwnerOrAdmin && !editingOrgName && (
            <button
              onClick={() => setEditingOrgName(true)}
              className="flex items-center gap-1.5 px-3 py-2 text-xs font-medium rounded-xl glass-surface hover:text-[#0084FF] transition-colors"
            >
              <Edit2 className="w-3.5 h-3.5" />
              <span>Rename Workspace</span>
            </button>
          )}
        </div>

        {editingOrgName && (
          <form onSubmit={handleUpdateOrgName} className="mt-4 flex items-center gap-2">
            <input
              type="text"
              value={orgNameInput}
              onChange={(e) => setOrgNameInput(e.target.value)}
              className="px-3 py-2 text-xs rounded-xl glass-recessed text-slate-900 dark:text-white focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
              placeholder="Workspace Name"
              required
            />
            <button
              type="submit"
              disabled={isUpdatingOrg}
              className="px-4 py-2 text-xs font-semibold rounded-xl glass-btn-primary"
            >
              {isUpdatingOrg ? 'Saving...' : 'Save'}
            </button>
            <button
              type="button"
              onClick={() => setEditingOrgName(false)}
              className="px-3 py-2 text-xs text-slate-500 hover:text-slate-700 dark:hover:text-slate-300"
            >
              Cancel
            </button>
          </form>
        )}

        {orgUpdateSuccess && (
          <div className="mt-3 p-3 rounded-xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-600 dark:text-emerald-400 text-xs flex items-center gap-2">
            <Check className="w-4 h-4 shrink-0" />
            <span>Workspace updated successfully!</span>
          </div>
        )}
      </div>

      {/* Invite Member Card */}
      {isOwnerOrAdmin && (
        <div className="p-6 rounded-2xl glass-surface space-y-4">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
              <UserPlus className="w-4 h-4 text-[#0084FF]" />
              <span>Invite New Team Member</span>
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Authorize a colleague to collaborate in this workspace with defined tenant role
            </p>
          </div>

          {inviteSuccess && (
            <div className="p-3.5 rounded-xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-600 dark:text-emerald-400 text-xs flex items-center gap-2">
              <Check className="w-4 h-4 shrink-0" />
              <span>{inviteSuccess}</span>
            </div>
          )}

          {inviteError && (
            <div className="p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-600 dark:text-rose-400 text-xs flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{inviteError}</span>
            </div>
          )}

          <form onSubmit={handleSendInvite} className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
            <input
              type="email"
              required
              value={inviteEmail}
              onChange={(e) => setInviteEmail(e.target.value)}
              placeholder="colleague@organization.com"
              className="flex-1 px-3.5 py-2.5 text-xs rounded-xl glass-recessed text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
            />
            <select
              value={inviteRole}
              onChange={(e) => setInviteRole(e.target.value as OrganizationRole)}
              className="px-3.5 py-2.5 text-xs font-medium rounded-xl glass-recessed text-slate-900 dark:text-white focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
            >
              <option value="MEMBER">Role: MEMBER</option>
              {user?.role === 'OWNER' && <option value="ADMIN">Role: ADMIN</option>}
              <option value="VIEWER">Role: VIEWER</option>
            </select>
            <button
              type="submit"
              disabled={isSendingInvite || !inviteEmail.trim()}
              className="min-h-[44px] px-5 py-2.5 text-xs font-semibold rounded-xl glass-btn-primary whitespace-nowrap cursor-pointer disabled:opacity-50"
            >
              {isSendingInvite ? 'Sending...' : 'Send Invitation'}
            </button>
          </form>

          {/* Pending & Recent Invitations */}
          <div className="mt-6 pt-5 border-t border-slate-200/40 dark:border-slate-700/40">
            <div className="flex items-center justify-between mb-3">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                Invitations ({invitations.length})
              </h4>
              {loadingInvitations && (
                <span className="text-[11px] text-slate-400">Refreshing...</span>
              )}
            </div>
            {invitations.length === 0 ? (
              <p className="text-xs text-slate-500 dark:text-slate-400">
                No invitations sent for this organization yet.
              </p>
            ) : (
              <div className="space-y-2">
                {invitations.map((inv) => {
                  const isPending = inv.status === 'PENDING';
                  const isBusy = invitationActionId === inv.id;
                  return (
                    <div
                      key={inv.id}
                      className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 px-4 py-3 rounded-xl glass-recessed"
                    >
                      <div className="min-w-0">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-xs font-semibold text-slate-900 dark:text-white truncate">
                            {inv.email}
                          </span>
                          <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#0084FF]/15 text-[#0084FF]">
                            {inv.role}
                          </span>
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                              inv.status === 'PENDING'
                                ? 'bg-amber-500/15 text-amber-500'
                                : inv.status === 'ACCEPTED'
                                ? 'bg-emerald-500/15 text-emerald-500'
                                : 'bg-slate-500/15 text-slate-400'
                            }`}
                          >
                            {inv.status}
                          </span>
                        </div>
                        <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">
                          Expires {new Date(inv.expiresAt).toLocaleString()}
                          {inv.emailStatus ? ` · Email: ${inv.emailStatus}` : ''}
                        </p>
                      </div>
                      {isPending && (
                        <div className="flex items-center gap-2 shrink-0">
                          <button
                            type="button"
                            onClick={() => handleResendInvite(inv.id)}
                            disabled={isBusy}
                            className="px-3 py-1.5 text-[11px] font-semibold rounded-lg border border-slate-300/60 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-100/60 dark:hover:bg-slate-800/60 disabled:opacity-50 cursor-pointer"
                          >
                            {isBusy ? 'Working...' : 'Resend'}
                          </button>
                          <button
                            type="button"
                            onClick={() => handleRevokeInvite(inv.id)}
                            disabled={isBusy}
                            className="px-3 py-1.5 text-[11px] font-semibold rounded-lg bg-red-500/10 text-red-500 hover:bg-red-500/20 disabled:opacity-50 cursor-pointer"
                          >
                            Revoke
                          </button>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Members Flat Table for High Readability */}
      <div className="p-6 rounded-2xl glass-surface space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
              <Users className="w-4 h-4 text-[#0084FF]" />
              <span>Active Organization Members ({members.length})</span>
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Role authority strictly verified by Spring Security and Supabase PostgreSQL
            </p>
          </div>
          {loadingMembers && <Loader2 className="w-4 h-4 animate-spin text-[#0084FF]" />}
        </div>

        {membersError && (
          <div className="p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-600 dark:text-rose-400 text-xs flex items-center gap-2">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{membersError}</span>
          </div>
        )}

        <div className="divide-y divide-slate-200/60 dark:divide-slate-800/60">
          {members.length === 0 && !loadingMembers ? (
            <div className="py-8 text-center text-xs text-slate-500">
              No members found in this workspace.
            </div>
          ) : (
            members.map((m) => (
              <div key={m.id} className="py-3.5 flex items-center justify-between text-xs">
                <div className="space-y-0.5">
                  <div className="font-semibold text-slate-900 dark:text-white flex items-center gap-2">
                    <span>{m.fullName || m.email}</span>
                    {m.userId === user?.id && (
                      <span className="text-[10px] px-1.5 py-0.5 rounded bg-blue-500/10 text-blue-600 dark:text-blue-400">
                        You
                      </span>
                    )}
                  </div>
                  <div className="text-[11px] text-slate-500 dark:text-slate-400 font-mono">
                    {m.email} · Joined {new Date(m.joinedAt).toLocaleDateString()}
                  </div>
                </div>

                <div className="flex items-center gap-3">
                  {isOwnerOrAdmin && m.role !== 'OWNER' && m.userId !== user?.id ? (
                    <div className="flex items-center gap-2">
                      <select
                        value={m.role}
                        onChange={(e) =>
                          handleRoleChange(m.id, e.target.value as OrganizationRole)
                        }
                        className="px-2 py-1 text-xs rounded-lg glass-recessed text-slate-700 dark:text-slate-300 focus:outline-none"
                      >
                        <option value="ADMIN">ADMIN</option>
                        <option value="MEMBER">MEMBER</option>
                        <option value="VIEWER">VIEWER</option>
                      </select>
                      <button
                        onClick={() => handleRemoveMember(m.id)}
                        className="p-1 text-slate-400 hover:text-red-500 transition-colors"
                        title="Remove member"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ) : (
                    <span
                      className={`font-mono text-[10px] font-semibold px-2.5 py-0.5 rounded-md ${
                        m.role === 'OWNER'
                          ? 'bg-[#0084FF] text-white shadow-xs'
                          : m.role === 'ADMIN'
                          ? 'bg-[#319AFF]/20 text-[#0084FF] dark:text-[#60B1FF] border border-[#0084FF]/30'
                          : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                      }`}
                    >
                      {m.role}
                    </span>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
