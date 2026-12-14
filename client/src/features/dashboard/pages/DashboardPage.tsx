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
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 space-y-6">
      {/* Personalized Greeting & Quick Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#DDD4DC] dark:border-[#432E43] pb-5">
        <div>
          <h1 className="font-editorial text-2xl sm:text-3xl font-semibold text-[#2A1C2A] dark:text-[#F5F2F4]">
            Welcome back, {user?.fullName?.split(' ')[0] || 'Team'}
          </h1>
          <div className="flex items-center gap-2 text-xs text-[#746072] dark:text-[#BDA9BC] mt-1">
            <span>{user?.organization || 'Apex Engineering'}</span>
            <span aria-hidden="true">·</span>
            <span>Active Sprint 43</span>
            <span aria-hidden="true">·</span>
            <span>{meetings.length} Recorded Meetings</span>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={() => dispatch(openUploadModal())}
            className="flex items-center gap-2 px-4 py-2 text-xs font-semibold text-white bg-[#9C638F] hover:bg-[#855179] active:scale-95 rounded-lg shadow-sm transition-all whitespace-nowrap"
          >
            <Upload className="w-4 h-4" />
            <span>Upload Recording</span>
          </button>
        </div>
      </div>

      {/* KPI Stats Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Card 1: Total Meetings */}
        <div className="p-4 rounded-xl bg-white dark:bg-[#2A1C2A] border border-[#DDD4DC] dark:border-[#432E43] shadow-xs">
          <div className="flex items-center justify-between text-xs text-[#746072] dark:text-[#BDA9BC] mb-2">
            <span>Total Sessions</span>
            <CalendarDays className="w-4 h-4 text-[#9C638F] dark:text-[#FED4A0]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#2A1C2A] dark:text-[#F5F2F4]">
            {stats?.totalMeetings || meetings.length}
          </div>
          <div className="text-[11px] text-[#746072] dark:text-[#BDA9BC] mt-1">
            100% transcribed & searchable
          </div>
        </div>

        {/* Card 2: Cumulative Duration */}
        <div className="p-4 rounded-xl bg-white dark:bg-[#2A1C2A] border border-[#DDD4DC] dark:border-[#432E43] shadow-xs">
          <div className="flex items-center justify-between text-xs text-[#746072] dark:text-[#BDA9BC] mb-2">
            <span>Recorded Audio</span>
            <Clock className="w-4 h-4 text-[#9C638F] dark:text-[#FED4A0]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#2A1C2A] dark:text-[#F5F2F4]">
            {Math.floor((stats?.totalDurationMinutes || 1140) / 60)}h {(stats?.totalDurationMinutes || 1140) % 60}m
          </div>
          <div className="text-[11px] text-[#746072] dark:text-[#BDA9BC] mt-1">
            42.8 GB total cloud vault
          </div>
        </div>

        {/* Card 3: Pending Action Items */}
        <div className="p-4 rounded-xl bg-white dark:bg-[#2A1C2A] border border-[#DDD4DC] dark:border-[#432E43] shadow-xs">
          <div className="flex items-center justify-between text-xs text-[#746072] dark:text-[#BDA9BC] mb-2">
            <span>Pending Deliverables</span>
            <CheckSquare className="w-4 h-4 text-[#FED4A0]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#2A1C2A] dark:text-[#F5F2F4]">
            {pendingItems.length}
          </div>
          <div className="text-[11px] text-[#746072] dark:text-[#BDA9BC] mt-1">
            Across 3 active workstreams
          </div>
        </div>

        {/* Card 4: AI Insights Generated */}
        <div className="p-4 rounded-xl bg-white dark:bg-[#2A1C2A] border border-[#DDD4DC] dark:border-[#432E43] shadow-xs">
          <div className="flex items-center justify-between text-xs text-[#746072] dark:text-[#BDA9BC] mb-2">
            <span>Executive Decisions</span>
            <Sparkles className="w-4 h-4 text-[#9C638F] dark:text-[#FED4A0]" />
          </div>
          <div className="font-mono tabular-nums text-2xl font-bold text-[#2A1C2A] dark:text-[#F5F2F4]">
            14
          </div>
          <div className="text-[11px] text-[#746072] dark:text-[#BDA9BC] mt-1 flex items-center gap-1">
            <TrendingUp className="w-3 h-3 text-[#16A34A]" />
            <span>+4 extracted this week</span>
          </div>
        </div>
      </div>

      {/* Main Content Split: Recent Meetings + Action Items Side Panel */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Recent Meetings (2 Cols) */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-[#2A1C2A] dark:text-[#F5F2F4]">
              Recent Meeting Notes
            </h2>
            <button
              onClick={() => navigate('/app/meetings')}
              className="text-xs text-[#9C638F] dark:text-[#FED4A0] hover:underline flex items-center gap-1"
            >
              <span>View all</span>
              <ArrowRight className="w-3 h-3" />
            </button>
          </div>

          <div className="space-y-3">
            {meetings.map((meeting) => (
              <div
                key={meeting.id}
                onClick={() => handleOpenMeeting(meeting)}
                className="group p-4 rounded-xl bg-white dark:bg-[#2A1C2A] border border-[#DDD4DC] dark:border-[#432E43] hover:border-[#9C638F]/60 dark:hover:border-[#FED4A0]/50 transition-all cursor-pointer shadow-xs flex flex-col sm:flex-row sm:items-center justify-between gap-4"
              >
                <div className="space-y-1.5 flex-1 min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-semibold uppercase tracking-wider text-[#9C638F] dark:text-[#FED4A0]">
                      {meeting.type.replace('_', ' ')}
                    </span>
                    <span aria-hidden="true" className="text-[#DDD4DC] dark:text-[#432E43]">·</span>
                    <span className="text-xs text-[#746072] dark:text-[#BDA9BC]">
                      {new Date(meeting.date).toLocaleDateString(undefined, {
                        month: 'short',
                        day: 'numeric',
                        year: 'numeric',
                      })}
                    </span>
                  </div>

                  <h3 className="text-sm font-semibold text-[#2A1C2A] dark:text-[#F5F2F4] group-hover:text-[#9C638F] dark:group-hover:text-[#FED4A0] transition-colors truncate">
                    {meeting.title}
                  </h3>

                  <div className="flex items-center gap-3 text-xs text-[#746072] dark:text-[#BDA9BC]">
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
                    onClick={(e) => {
                      e.stopPropagation();
                      handleOpenMeeting(meeting);
                    }}
                    className="p-2 rounded-lg bg-[#F5F2F4] dark:bg-[#1B111B] text-[#9C638F] dark:text-[#FED4A0] group-hover:bg-[#9C638F] group-hover:text-white transition-colors"
                    title="Open meeting workspace"
                  >
                    <Play className="w-4 h-4 fill-current" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Right Column: Pending Action Items Board */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-[#2A1C2A] dark:text-[#F5F2F4]">
              Priority Deliverables
            </h2>
            <button
              onClick={() => navigate('/app/action-items')}
              className="text-xs text-[#9C638F] dark:text-[#FED4A0] hover:underline flex items-center gap-1"
            >
              <span>Manage</span>
              <ArrowRight className="w-3 h-3" />
            </button>
          </div>

          <div className="p-4 rounded-xl bg-white dark:bg-[#2A1C2A] border border-[#DDD4DC] dark:border-[#432E43] space-y-3">
            {pendingItems.length === 0 ? (
              <div className="text-center py-8 text-xs text-[#746072] dark:text-[#BDA9BC]">
                No pending deliverables. All clear!
              </div>
            ) : (
              pendingItems.map((item) => (
                <div
                  key={item.id}
                  className="flex items-start gap-3 p-2.5 rounded-lg hover:bg-[#F5F2F4] dark:hover:bg-[#1B111B] transition-colors"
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
                    className="mt-0.5 text-[#746072] dark:text-[#BDA9BC] hover:text-[#16A34A] transition-colors shrink-0"
                  >
                    {item.status === 'completed' ? (
                      <CheckCircle2 className="w-4 h-4 text-[#16A34A]" />
                    ) : (
                      <Circle className="w-4 h-4" />
                    )}
                  </button>
                  <div className="flex-1 min-w-0">
                    <p className="text-xs font-medium text-[#2A1C2A] dark:text-[#F5F2F4] leading-snug">
                      {item.task}
                    </p>
                    <div className="flex items-center gap-2 text-[11px] text-[#746072] dark:text-[#BDA9BC] mt-1">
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
                            : 'text-[#746072]'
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
