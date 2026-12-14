import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { openUploadModal } from '../../uploads/uploadSlice';
import { organizationApi } from '../../../lib/api/organization-api';
import { OrganizationMemberResponse } from '../../../types/api';
import {
  Users,
  HardDrive,
  CalendarDays,
  TrendingUp,
  Plus,
  UserPlus,
  Settings,
  ShieldCheck,
  CheckCircle2,
} from 'lucide-react';

export const OwnerDashboard: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { organizations, activeOrgId } = useAppSelector((state) => state.auth);
  const { items: meetings, stats } = useAppSelector((state) => state.meetings);

  const [teamMembers, setTeamMembers] = useState<OrganizationMemberResponse[]>([]);

  const activeOrg = organizations.find((o) => o.id === activeOrgId) || organizations[0];

  useEffect(() => {
    if (activeOrg?.id) {
      organizationApi.listMembers(activeOrg.id, 0, 10).then((page) => {
        setTeamMembers(page.content);
      }).catch(() => {});
    }
  }, [activeOrg?.id]);

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 space-y-6">
      {/* Header with Organization Context */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-black/5 dark:border-white/10 pb-5">
        <div>
          <div className="flex items-center gap-2">
            <span className="px-2 py-0.5 rounded-full bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] font-mono text-[10px] font-bold uppercase tracking-wider border border-[#0084FF]/20">
              OWNER PORTAL
            </span>
            <span aria-hidden="true" className="text-black/20 dark:text-white/20">·</span>
            <span className="text-xs text-[#667085] dark:text-[#94A3B8]">
              {activeOrg?.name || 'Apex Engineering Labs'}
            </span>
          </div>
          <h1 className="font-heading text-2xl sm:text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-1.5">
            Organization Governance & Vault
          </h1>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={() => dispatch(openUploadModal())}
            className="glass-btn-primary flex items-center gap-1.5 px-4 py-2.5 text-xs shadow-md"
          >
            <Plus className="w-4 h-4" />
            <span>Upload Meeting</span>
          </button>
        </div>
      </div>

      {/* Organization KPI Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Org Meetings */}
        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Org-Wide Meetings</span>
            <CalendarDays className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {stats?.totalMeetings || meetings.length}
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            100% transcript & decision indexed
          </div>
        </div>

        {/* Active Seats */}
        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Provisioned Seats</span>
            <Users className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {activeOrg?.memberCount || 38} / 50
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            Enterprise Tier · 12 seats available
          </div>
        </div>

        {/* Cloud Vault Storage */}
        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Encrypted Cloud Vault</span>
            <HardDrive className="w-4 h-4 text-[#319AFF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {activeOrg?.vaultUsedGb || 42.8} <span className="text-sm font-normal text-[#667085] dark:text-[#94A3B8]">GB</span>
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            Limit: {activeOrg?.vaultLimitGb || 250} GB
          </div>
        </div>

        {/* Executive Decisions */}
        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Organizational Velocity</span>
            <TrendingUp className="w-4 h-4 text-[#16A34A] dark:text-[#22C55E]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            88.4%
          </div>
          <div className="text-[11px] text-[#16A34A] dark:text-[#22C55E] font-semibold mt-1">
            +14% task resolution speed
          </div>
        </div>
      </div>

      {/* Main Split: Member Management + Organization Settings */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Team Members Directory (2 cols) */}
        <div className="lg:col-span-2 glass-elevated p-6 space-y-4">
          <div className="flex items-center justify-between border-b border-black/5 dark:border-white/10 pb-3.5">
            <div>
              <h2 className="font-heading text-base font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Team & Role Administration
              </h2>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
                Server-enforced role assignments and tenant privileges
              </p>
            </div>
            <button
              onClick={() => navigate('/app/organization')}
              className="glass-btn-secondary flex items-center gap-1.5 px-3 py-1.5 text-xs text-[#0084FF] dark:text-[#60B1FF]"
            >
              <UserPlus className="w-3.5 h-3.5" />
              <span>Invite Member</span>
            </button>
          </div>

          <div className="divide-y divide-black/5 dark:divide-white/10">
            {teamMembers.map((member) => (
              <div key={member.id} className="py-3 flex items-center justify-between text-xs">
                <div className="space-y-0.5">
                  <div className="font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                    {member.fullName || member.email}
                  </div>
                  <div className="text-[11px] text-[#667085] dark:text-[#94A3B8]">
                    {member.email} · Joined {new Date(member.joinedAt).toLocaleDateString()}
                  </div>
                </div>

                <div className="flex items-center gap-2">
                  <span
                    className={`font-mono text-[10px] font-bold px-2 py-0.5 rounded-md ${
                      member.role === 'OWNER'
                        ? 'bg-[#0084FF] text-white shadow-xs'
                        : member.role === 'ADMIN'
                        ? 'bg-[#60B1FF]/20 text-[#0084FF] dark:text-[#60B1FF] border border-[#0084FF]/20'
                        : 'bg-black/5 dark:bg-white/10 text-[#667085] dark:text-[#94A3B8]'
                    }`}
                  >
                    {member.role}
                  </span>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Organization Controls & Audit (1 col) */}
        <div className="glass-elevated p-6 space-y-4">
          <div className="border-b border-black/5 dark:border-white/10 pb-3.5">
            <h2 className="font-heading text-base font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              Workspace Policies
            </h2>
            <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
              Owner-only governance settings
            </p>
          </div>

          <div className="space-y-3 text-xs">
            <div className="glass-recessed p-3.5 space-y-1 rounded-xl">
              <div className="font-semibold text-[#171B2B] dark:text-[#F8FAFC]">Data Retention Policy</div>
              <div className="text-[11px] text-[#667085] dark:text-[#94A3B8]">
                Meeting recordings automatically encrypted and archived after 90 days.
              </div>
            </div>

            <div className="glass-recessed p-3.5 space-y-1 rounded-xl">
              <div className="font-semibold text-[#171B2B] dark:text-[#F8FAFC]">Zero-Retention Boundary</div>
              <div className="text-[11px] text-[#667085] dark:text-[#94A3B8]">
                Zero third-party model training enabled. Server-authoritative private processing.
              </div>
            </div>

            <button
              onClick={() => navigate('/app/settings')}
              className="glass-btn-secondary w-full py-2.5 px-3 text-xs flex items-center justify-center gap-1.5"
            >
              <Settings className="w-3.5 h-3.5" />
              <span>Configure Organization Settings</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
