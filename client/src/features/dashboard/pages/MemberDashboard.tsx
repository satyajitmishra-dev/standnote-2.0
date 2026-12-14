import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { openUploadModal } from '../../uploads/uploadSlice';
import { setActiveMeeting } from '../../meetings/slices/meetingsSlice';
import { toggleActionItemStatus } from '../../action-items/actionItemsSlice';
import {
  CalendarDays,
  CheckSquare,
  Clock,
  Sparkles,
  ArrowRight,
  Upload,
  CheckCircle2,
  Circle,
  Play,
} from 'lucide-react';

export const MemberDashboard: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { user } = useAppSelector((state) => state.auth);
  const { items: meetings } = useAppSelector((state) => state.meetings);
  const { items: actionItems } = useAppSelector((state) => state.actionItems);

  const myMeetings = meetings;

  const myActionItems = actionItems.filter(
    (item) =>
      item.assigneeEmail === user?.email ||
      item.assigneeName.includes(user?.fullName?.split(' ')[0] || 'Sophia') ||
      item.assigneeName === 'You'
  );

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
              PERSONAL PRODUCTIVITY
            </span>
            <span aria-hidden="true" className="text-black/20 dark:text-white/20">·</span>
            <span className="text-xs text-[#667085] dark:text-[#94A3B8]">
              {user?.organization}
            </span>
          </div>
          <h1 className="font-heading text-2xl sm:text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-1.5">
            Welcome, {user?.fullName || 'Member'}
          </h1>
        </div>

        <button
          onClick={() => dispatch(openUploadModal())}
          className="glass-btn-primary flex items-center gap-1.5 px-4 py-2.5 text-xs shadow-md"
        >
          <Upload className="w-4 h-4" />
          <span>Upload Recording</span>
        </button>
      </div>

      {/* Personal KPI Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>My Attended Meetings</span>
            <CalendarDays className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {myMeetings.length}
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            Personal transcripts and summaries
          </div>
        </div>

        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>My Assigned Tasks</span>
            <CheckSquare className="w-4 h-4 text-[#319AFF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {myActionItems.filter((i) => i.status !== 'completed').length}
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            {myActionItems.filter((i) => i.status === 'completed').length} completed deliverables
          </div>
        </div>

        <div className="glass-card-interactive p-5">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Time Saved This Week</span>
            <Sparkles className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            3.4h
          </div>
          <div className="text-[11px] text-[#16A34A] dark:text-[#22C55E] font-semibold mt-1">
            Via automated briefings
          </div>
        </div>
      </div>

      {/* Personal Meetings & Deliverables Split */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: My Meetings (2 cols) */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-heading text-base font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              My Recent Meetings
            </h2>
            <button
              onClick={() => navigate('/app/meetings')}
              className="text-xs font-semibold text-[#0084FF] dark:text-[#60B1FF] hover:underline flex items-center gap-1"
            >
              <span>View all</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="space-y-3">
            {myMeetings.slice(0, 3).map((meeting) => (
              <div
                key={meeting.id}
                onClick={() => handleOpenMeeting(meeting)}
                className="glass-surface p-4 flex items-center justify-between gap-4 rounded-xl cursor-pointer hover:border-[#0084FF]/30 transition-all"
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
                  <h3 className="text-sm font-semibold text-[#171B2B] dark:text-[#F8FAFC] truncate">
                    {meeting.title}
                  </h3>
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

        {/* Right Column: My Action Items (1 col) */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-heading text-base font-bold text-[#171B2B] dark:text-[#F8FAFC]">
              My Action Items
            </h2>
            <button
              onClick={() => navigate('/app/action-items')}
              className="text-xs font-semibold text-[#0084FF] dark:text-[#60B1FF] hover:underline flex items-center gap-1"
            >
              <span>Manage</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="glass-elevated p-5 space-y-3 rounded-2xl">
            {myActionItems.length === 0 ? (
              <div className="text-center py-6 text-xs text-[#667085] dark:text-[#94A3B8]">
                No action items currently assigned to you.
              </div>
            ) : (
              myActionItems.map((item) => (
                <div
                  key={item.id}
                  className="glass-recessed flex items-start gap-2.5 p-3 rounded-xl"
                >
                  <button
                    onClick={() =>
                      dispatch(
                        toggleActionItemStatus({
                          id: item.id,
                          currentStatus: item.status,
                        })
                      )
                    }
                    className="mt-0.5 text-[#667085] dark:text-[#94A3B8] hover:text-[#16A34A] transition-colors shrink-0"
                  >
                    {item.status === 'completed' ? (
                      <CheckCircle2 className="w-4 h-4 text-[#16A34A] dark:text-[#22C55E]" />
                    ) : (
                      <Circle className="w-4 h-4" />
                    )}
                  </button>
                  <div className="min-w-0 flex-1">
                    <p
                      className={`text-xs ${
                        item.status === 'completed'
                          ? 'line-through text-[#667085] dark:text-[#94A3B8]'
                          : 'text-[#171B2B] dark:text-[#F8FAFC] font-medium'
                      }`}
                    >
                      {item.task}
                    </p>
                    <div className="flex items-center gap-2 text-[10px] text-[#667085] dark:text-[#94A3B8] mt-1 font-mono">
                      <span>Due {item.dueDate}</span>
                      <span aria-hidden="true">·</span>
                      <span className="font-semibold text-[#0084FF] dark:text-[#60B1FF]">{item.priority}</span>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
