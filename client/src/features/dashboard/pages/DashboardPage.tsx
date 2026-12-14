import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { openUploadModal } from '../../uploads/uploadSlice';
import { setActiveMeeting } from '../../meetings/slices/meetingsSlice';
import { toggleActionItemStatus } from '../../action-items/actionItemsSlice';
import {
  CalendarDays,
  Clock,
  CheckSquare,
  Sparkles,
  ArrowRight,
  Upload,
  Play,
  CheckCircle2,
  Circle,
  TrendingUp,
} from 'lucide-react';

export const DashboardPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { user } = useAppSelector((state) => state.auth);
  const { items: meetings, stats, isLoading } = useAppSelector((state) => state.meetings);
  const { items: actionItems } = useAppSelector((state) => state.actionItems);

  const pendingItems = actionItems.filter((i) => i.status !== 'completed').slice(0, 4);

  const formatDuration = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}m ${secs > 0 ? `${secs}s` : ''}`;
  };

  const handleOpenMeeting = (meeting: any) => {
    dispatch(setActiveMeeting(meeting));
    navigate(`/app/meetings/${meeting.id}`);
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">
      {/* Personalized Greeting & Quick Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-black/5 dark:border-white/10 pb-5">
        <div className="min-w-0">
          <h1 className="font-heading text-2xl sm:text-3xl font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">
            Welcome back, {user?.fullName?.split(' ')[0] || 'Team'}
          </h1>
          <div className="flex flex-wrap items-center gap-2 text-xs text-[#667085] dark:text-[#94A3B8] mt-1">
            <span>{user?.organization || 'StandNote Workspace'}</span>
            <span aria-hidden="true">·</span>
            <span>{meetings.length} Recorded Meetings</span>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => dispatch(openUploadModal())}
            className="glass-btn-primary min-h-[44px] flex items-center gap-2 px-4 py-2.5 text-xs font-semibold rounded-xl shadow-sm transition-all whitespace-nowrap cursor-pointer"
          >
            <Upload className="w-4 h-4" />
            <span>Upload Recording</span>
          </button>
        </div>
      </div>

      {/* KPI Stats Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Card 1: Total Meetings */}
        <div className="glass-card-interactive p-4 rounded-2xl">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Total Sessions</span>
            <CalendarDays className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {stats?.totalMeetings ?? meetings.length}
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            AI transcribed &amp; searchable
          </div>
        </div>

        {/* Card 2: Cumulative Duration */}
        <div className="glass-card-interactive p-4 rounded-2xl">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Recorded Audio</span>
            <Clock className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {Math.floor((stats?.totalDurationMinutes || 0) / 60)}h {(stats?.totalDurationMinutes || 0) % 60}m
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            Across active workspace sessions
          </div>
        </div>

        {/* Card 3: Pending Action Items */}
        <div className="glass-card-interactive p-4 rounded-2xl">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Pending Deliverables</span>
            <CheckSquare className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {pendingItems.length}
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
            Open follow-up tasks
          </div>
        </div>

        {/* Card 4: AI Insights Generated */}
        <div className="glass-card-interactive p-4 rounded-2xl">
          <div className="flex items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] mb-2">
            <span>Action Items Tracked</span>
            <Sparkles className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">
            {actionItems.length}
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1 flex items-center gap-1">
            <TrendingUp className="w-3 h-3 text-emerald-500" />
            <span>Synced from meeting notes</span>
          </div>
        </div>
      </div>

      {/* Main Content Split: Recent Meetings + Action Items Side Panel */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Recent Meetings (2 Cols) */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
              Recent Meeting Notes
            </h2>
            <button
              type="button"
              onClick={() => navigate('/app/meetings')}
              className="min-h-[40px] px-2 text-xs text-[#0084FF] dark:text-[#60B1FF] hover:underline flex items-center gap-1 cursor-pointer"
            >
              <span>View all</span>
              <ArrowRight className="w-3 h-3" />
            </button>
          </div>

          <div className="space-y-3">
            {isLoading && meetings.length === 0 ? (
              <div className="glass-surface p-6 rounded-2xl text-xs text-[#667085] dark:text-[#94A3B8] text-center">
                Loading recent workspace meetings...
              </div>
            ) : meetings.length === 0 ? (
              <div className="glass-surface p-6 rounded-2xl text-xs text-[#667085] dark:text-[#94A3B8] text-center">
                No meetings recorded yet. Upload a recording or use the Chrome extension to get started.
              </div>
            ) : (
              meetings.slice(0, 6).map((meeting) => (
                <div
                  key={meeting.id}
                  onClick={() => handleOpenMeeting(meeting)}
                  className="glass-card-interactive group p-4 rounded-2xl cursor-pointer flex flex-col sm:flex-row sm:items-center justify-between gap-4"
                >
                  <div className="space-y-1.5 flex-1 min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-xs font-semibold uppercase tracking-wider text-[#0084FF] dark:text-[#60B1FF]">
                        {meeting.type.replace('_', ' ')}
                      </span>
                      <span aria-hidden="true" className="text-[#667085]/40">·</span>
                      <span className="text-xs text-[#667085] dark:text-[#94A3B8]">
                        {new Date(meeting.date).toLocaleDateString(undefined, {
                          month: 'short',
                          day: 'numeric',
                          year: 'numeric',
                        })}
                      </span>
                    </div>

                    <h3 className="text-sm font-semibold text-[#171B2B] dark:text-[#F8FAFC] group-hover:text-[#0084FF] dark:group-hover:text-[#60B1FF] transition-colors truncate">
                      {meeting.title}
                    </h3>

                    <div className="flex flex-wrap items-center gap-2 sm:gap-3 text-xs text-[#667085] dark:text-[#94A3B8]">
                      <span className="font-mono tabular-nums">{formatDuration(meeting.durationSeconds)}</span>
                      <span aria-hidden="true">·</span>
                      <span>{meeting.participants.length} Attendees</span>
                      {meeting.actionItems && meeting.actionItems.length > 0 && (
                        <>
                          <span aria-hidden="true">·</span>
                          <span className="font-mono tabular-nums">{meeting.actionItems.length} Deliverables</span>
                        </>
                      )}
                    </div>
                  </div>

                  <div className="flex items-center gap-2 self-start sm:self-center shrink-0">
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleOpenMeeting(meeting);
                      }}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2.5 rounded-xl bg-[#0084FF]/10 dark:bg-[#0084FF]/20 text-[#0084FF] dark:text-[#60B1FF] group-hover:bg-[#0084FF] group-hover:text-white transition-colors"
                      aria-label={`Open ${meeting.title}`}
                      title="Open meeting workspace"
                    >
                      <Play className="w-4 h-4 fill-current" />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Right Column: Pending Action Items Board */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
              Priority Deliverables
            </h2>
            <button
              type="button"
              onClick={() => navigate('/app/action-items')}
              className="min-h-[40px] px-2 text-xs text-[#0084FF] dark:text-[#60B1FF] hover:underline flex items-center gap-1 cursor-pointer"
            >
              <span>Manage</span>
              <ArrowRight className="w-3 h-3" />
            </button>
          </div>

          <div className="glass-surface p-4 rounded-2xl space-y-3">
            {pendingItems.length === 0 ? (
              <div className="text-center py-8 text-xs text-[#667085] dark:text-[#94A3B8]">
                No pending deliverables. All clear!
              </div>
            ) : (
              pendingItems.map((item) => (
                <div
                  key={item.id}
                  className="flex items-start gap-3 p-2.5 rounded-xl hover:bg-black/5 dark:hover:bg-white/5 transition-colors"
                >
                  <button
                    type="button"
                    onClick={() =>
                      dispatch(
                        toggleActionItemStatus({
                          id: item.id,
                          currentStatus: item.status,
                        })
                      )
                    }
                    className="min-h-[36px] min-w-[36px] flex items-center justify-center text-[#667085] dark:text-[#94A3B8] hover:text-emerald-500 transition-colors shrink-0 cursor-pointer"
                    aria-label={`Mark "${item.task}" complete`}
                  >
                    {item.status === 'completed' ? (
                      <CheckCircle2 className="w-4 h-4 text-emerald-500" />
                    ) : (
                      <Circle className="w-4 h-4" />
                    )}
                  </button>
                  <div className="flex-1 min-w-0">
                    <p className="text-xs font-medium text-[#171B2B] dark:text-[#F8FAFC] leading-snug">
                      {item.task}
                    </p>
                    <div className="flex flex-wrap items-center gap-2 text-[11px] text-[#667085] dark:text-[#94A3B8] mt-1">
                      <span>{item.assigneeName}</span>
                      <span aria-hidden="true">·</span>
                      <span className="font-mono tabular-nums">Due {item.dueDate}</span>
                      <span aria-hidden="true">·</span>
                      <span
                        className={`font-semibold ${
                          item.priority === 'high'
                            ? 'text-[#DC2626]'
                            : item.priority === 'medium'
                            ? 'text-[#D97706]'
                            : 'text-[#667085]'
                        }`}
                      >
                        {item.priority}
                      </span>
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
