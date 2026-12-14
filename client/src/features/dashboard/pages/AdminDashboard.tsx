import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { openUploadModal } from '../../uploads/uploadSlice';
import { setActiveMeeting } from '../../meetings/slices/meetingsSlice';
import {
  CalendarDays,
  Clock,
  CheckSquare,
  Upload,
  Play,
  ArrowRight,
  Sparkles,
} from 'lucide-react';

export const AdminDashboard: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { user } = useAppSelector((state) => state.auth);
  const { items: meetings } = useAppSelector((state) => state.meetings);
  const { items: actionItems } = useAppSelector((state) => state.actionItems);

  const pendingDeliverables = actionItems.filter((i) => i.status !== 'completed');

  const formatDuration = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    return `${mins}m`;
  };

  const handleOpenMeeting = (meeting: any) => {
    dispatch(setActiveMeeting(meeting));
    navigate(`/app/meetings/${meeting.id}`);
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-black/5 dark:border-white/10 pb-5">
        <div>
          <div className="flex items-center gap-2">
            <span className="px-2 py-0.5 rounded-full bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] font-mono text-[10px] font-bold uppercase tracking-wider border border-[#0084FF]/20">
              OPERATIONAL MANAGEMENT
            </span>
            <span aria-hidden="true" className="text-black/20 dark:text-white/20">·</span>
            <span className="text-xs text-[#667085] dark:text-[#94A3B8]">
              Admin Operations ({user?.organization})
            </span>
          </div>
          <h1 className="font-heading text-2xl sm:text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-1.5">
            Meeting Pipeline & Operational Health
          </h1>
        </div>

        <button
          onClick={() => dispatch(openUploadModal())}
          className="glass-btn-primary flex items-center gap-1.5 px-4 py-2.5 text-xs shadow-md"
        >
          <Upload className="w-4 h-4" />
          <span>Ingest Audio</span>
        </button>
      </div>

      {/* Operational Metrics */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Managed Sessions</span>
            <CalendarDays className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {meetings.length}
          </div>
          <div className="text-[11px] text-[#16A34A] dark:text-[#22C55E] font-semibold mt-1">
            All pipelines synchronized
          </div>
        </div>

        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Active Team Deliverables</span>
            <CheckSquare className="w-4 h-4 text-[#319AFF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {pendingDeliverables.length}
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            Across engineering sprints
          </div>
        </div>

        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>AI Summarization Latency</span>
            <Sparkles className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            1.8s
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            Server-side processing queue
          </div>
        </div>
      </div>

      {/* Managed Sessions Table in Liquid Glass */}
      <div className="glass-elevated p-6 space-y-4 rounded-2xl">
        <div className="flex items-center justify-between border-b border-black/5 dark:border-white/10 pb-3.5">
          <div>
            <h2 className="font-heading text-base font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              Managed Team Sessions
            </h2>
            <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
              Review operational meeting recordings, status, and summaries
            </p>
          </div>
          <button
            onClick={() => navigate('/app/meetings')}
            className="text-xs font-semibold text-[#0084FF] dark:text-[#60B1FF] hover:underline flex items-center gap-1"
          >
            <span>All Meetings</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </button>
        </div>

        <div className="space-y-2.5">
          {meetings.map((meeting) => (
            <div
              key={meeting.id}
              onClick={() => handleOpenMeeting(meeting)}
              className="glass-surface p-4 flex items-center justify-between gap-4 cursor-pointer hover:border-[#0084FF]/30 transition-all rounded-xl"
            >
              <div className="space-y-1 min-w-0">
                <div className="flex items-center gap-2">
                  <span className="font-semibold text-xs text-[#0084FF] dark:text-[#60B1FF] uppercase tracking-wider">
                    {meeting.type.replace('_', ' ')}
                  </span>
                  <span aria-hidden="true" className="text-black/15 dark:text-white/20">·</span>
                  <span className="text-xs text-[#667085] dark:text-[#94A3B8]">
                    {new Date(meeting.date).toLocaleDateString(undefined, { month: 'short', day: 'numeric' })}
                  </span>
                </div>
                <div className="text-sm font-semibold text-[#171B2B] dark:text-[#F8FAFC] truncate">
                  {meeting.title}
                </div>
              </div>

              <div className="flex items-center gap-3 shrink-0 text-xs font-mono tabular-nums text-[#667085] dark:text-[#94A3B8]">
                <Clock className="w-3.5 h-3.5" />
                <span>{formatDuration(meeting.durationSeconds)}</span>
                <div className="w-8 h-8 rounded-lg bg-[#0084FF] text-white flex items-center justify-center shadow-sm">
                  <Play className="w-3.5 h-3.5 fill-current ml-0.5" />
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
