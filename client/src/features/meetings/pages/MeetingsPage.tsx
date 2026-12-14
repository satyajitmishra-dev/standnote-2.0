import React, { useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import {
  setSearchQuery,
  setTypeFilter,
  setSortBy,
  setActiveMeeting,
} from '../slices/meetingsSlice';
import { openUploadModal } from '../../uploads/uploadSlice';
import {
  Search,
  Clock,
  Upload,
  Filter,
  Users,
  ChevronRight,
  Sparkles,
} from 'lucide-react';

export const MeetingsPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { items: meetings, filters } = useAppSelector((state) => state.meetings);

  const filteredMeetings = useMemo(() => {
    return meetings
      .filter((m) => {
        const matchesSearch =
          filters.searchQuery === '' ||
          m.title.toLowerCase().includes(filters.searchQuery.toLowerCase()) ||
          m.description?.toLowerCase().includes(filters.searchQuery.toLowerCase()) ||
          m.tags.some((t) => t.toLowerCase().includes(filters.searchQuery.toLowerCase()));

        const matchesType =
          filters.typeFilter === 'all' || m.type === filters.typeFilter;

        return matchesSearch && matchesType;
      })
      .sort((a, b) => {
        if (filters.sortBy === 'date_desc') {
          return new Date(b.date).getTime() - new Date(a.date).getTime();
        }
        if (filters.sortBy === 'date_asc') {
          return new Date(a.date).getTime() - new Date(b.date).getTime();
        }
        if (filters.sortBy === 'duration_desc') {
          return b.durationSeconds - a.durationSeconds;
        }
        return a.title.localeCompare(b.title);
      });
  }, [meetings, filters]);

  const handleOpenDetail = (meeting: any) => {
    dispatch(setActiveMeeting(meeting));
    navigate(`/app/meetings/${meeting.id}`);
  };

  const formatDuration = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}m ${secs > 0 ? `${secs}s` : ''}`;
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      {/* Header & Controls */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div>
          <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-[11px] font-semibold text-[#0084FF] bg-[#0084FF]/10 dark:bg-[#0084FF]/20 border border-[#0084FF]/20 mb-2">
            <Sparkles className="w-3 h-3" />
            <span>AI Diarized & Summarized</span>
          </div>
          <h1 className="font-display text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-white tracking-tight">
            Meeting Vault
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 mt-1">
            Search transcripts, review Gemini summaries, decisions, and trackable action items
          </p>
        </div>

        <button
          type="button"
          onClick={() => dispatch(openUploadModal())}
          className="glass-btn-primary min-h-[44px] flex items-center gap-2 px-4 py-2.5 text-xs font-semibold self-start sm:self-auto cursor-pointer"
        >
          <Upload className="w-4 h-4" />
          <span>Upload Audio / Video</span>
        </button>
      </div>

      {/* Filter and Search Bar */}
      <div className="flex flex-col md:flex-row items-stretch md:items-center gap-3">
        {/* Search Input */}
        <div className="relative flex-1">
          <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={filters.searchQuery}
            onChange={(e) => dispatch(setSearchQuery(e.target.value))}
            placeholder="Search meeting titles, speakers, topics, or keywords..."
            className="glass-recessed w-full pl-10 pr-4 py-2.5 text-xs text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
          />
        </div>

        {/* Type Segmented Filter */}
        <div className="glass-recessed flex items-center gap-1 p-1 overflow-x-auto max-w-full">
          {(['all', 'architecture', 'standup', 'executive', 'sprint_planning'] as const).map(
            (type) => (
              <button
                key={type}
                type="button"
                onClick={() => dispatch(setTypeFilter(type))}
                className={`min-h-[40px] px-3 py-1.5 text-xs font-medium rounded-lg transition-all whitespace-nowrap shrink-0 cursor-pointer ${
                  filters.typeFilter === type
                    ? 'glass-surface text-[#0084FF] dark:text-[#60B1FF] font-semibold shadow-xs'
                    : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
                }`}
              >
                {type === 'all'
                  ? 'All Sessions'
                  : type === 'sprint_planning'
                  ? 'Sprint Planning'
                  : type.charAt(0).toUpperCase() + type.slice(1)}
              </button>
            )
          )}
        </div>

        {/* Sort Dropdown */}
        <div className="relative shrink-0">
          <select
            value={filters.sortBy}
            onChange={(e) => dispatch(setSortBy(e.target.value as any))}
            className="glass-recessed w-full sm:w-auto px-3.5 py-2.5 text-xs text-slate-900 dark:text-white font-medium cursor-pointer focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
          >
            <option value="date_desc">Newest First</option>
            <option value="date_asc">Oldest First</option>
            <option value="duration_desc">Longest Duration</option>
            <option value="title_asc">Title A-Z</option>
          </select>
        </div>
      </div>

      {/* Meeting Cards List */}
      {filteredMeetings.length === 0 ? (
        <div className="glass-surface text-center py-16 p-8 space-y-4">
          <div className="glass-recessed w-12 h-12 mx-auto flex items-center justify-center text-[#0084FF]">
            <Filter className="w-6 h-6" />
          </div>
          <div>
            <h3 className="text-base font-semibold text-slate-900 dark:text-white">
              No matching meetings found
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 max-w-md mx-auto">
              Try adjusting your query or upload a new recording to process with the AI synthesis pipeline.
            </p>
          </div>
          <button
            onClick={() => dispatch(openUploadModal())}
            className="glass-btn-primary px-4 py-2 text-xs font-semibold cursor-pointer"
          >
            Upload New Session
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {filteredMeetings.map((meeting) => (
            <div
              key={meeting.id}
              onClick={() => handleOpenDetail(meeting)}
              className="glass-card-interactive group flex flex-col justify-between p-5 cursor-pointer relative overflow-hidden"
            >
              {/* Top status indicator line */}
              <div className="absolute top-0 left-0 right-0 h-1 bg-gradient-to-r from-transparent via-[#0084FF]/30 to-transparent group-hover:via-[#0084FF] transition-all" />

              <div className="space-y-3">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-[11px] tracking-wide uppercase px-2 py-0.5 rounded-md bg-[#0084FF]/10 text-[#0084FF] dark:bg-[#0084FF]/20 dark:text-[#60B1FF]">
                    {meeting.type.replace('_', ' ')}
                  </span>
                  <div className="flex items-center gap-1.5 font-mono text-slate-500 dark:text-slate-400 text-xs tabular-nums">
                    <Clock className="w-3.5 h-3.5 text-slate-400" />
                    <span>{formatDuration(meeting.durationSeconds)}</span>
                  </div>
                </div>

                <h3 className="text-sm font-semibold text-slate-900 dark:text-white group-hover:text-[#0084FF] dark:group-hover:text-[#60B1FF] transition-colors line-clamp-2 leading-snug">
                  {meeting.title}
                </h3>

                {meeting.description && (
                  <p className="text-xs text-slate-600 dark:text-slate-300 line-clamp-2 leading-relaxed">
                    {meeting.description}
                  </p>
                )}

                {meeting.tags && meeting.tags.length > 0 && (
                  <div className="flex flex-wrap gap-1.5 pt-1">
                    {meeting.tags.slice(0, 3).map((tag, idx) => (
                      <span
                        key={idx}
                        className="text-[10px] font-medium text-slate-600 dark:text-slate-400 px-2 py-0.5 rounded bg-slate-100 dark:bg-slate-800/60"
                      >
                        #{tag}
                      </span>
                    ))}
                  </div>
                )}
              </div>

              {/* Bottom Card Footer */}
              <div className="pt-4 mt-4 border-t border-slate-200/60 dark:border-slate-800/60 flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
                <div className="flex items-center gap-2">
                  <div className="flex -space-x-1.5 overflow-hidden">
                    {meeting.participants.slice(0, 3).map((p) => (
                      <div
                        key={p.id}
                        title={p.name}
                        className="inline-block h-6 w-6 rounded-full ring-2 ring-white dark:ring-[#171B2B] bg-gradient-to-br from-[#0084FF] to-[#319AFF] text-white text-[10px] font-bold flex items-center justify-center shadow-xs"
                      >
                        {p.name.charAt(0)}
                      </div>
                    ))}
                  </div>
                  <span className="text-[11px] font-medium">
                    {meeting.participants.length} attendee{meeting.participants.length !== 1 ? 's' : ''}
                  </span>
                </div>

                <div className="flex items-center gap-1 font-mono text-[11px]">
                  <span>
                    {new Date(meeting.date).toLocaleDateString(undefined, {
                      month: 'short',
                      day: 'numeric',
                    })}
                  </span>
                  <ChevronRight className="w-3.5 h-3.5 text-slate-400 group-hover:translate-x-0.5 group-hover:text-[#0084FF] transition-all" />
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
