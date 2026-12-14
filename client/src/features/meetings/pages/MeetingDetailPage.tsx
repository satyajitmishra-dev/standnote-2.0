import React, { useEffect, useState, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { fetchMeetingDetail } from '../slices/meetingsSlice';
import {
  setCurrentTime,
  togglePlaying,
  setPlaybackRate,
  setTranscriptSearch,
} from '../../transcripts/transcriptSlice';
import {
  generateSummaryWithGemini,
  setActiveSummaryTab,
} from '../../summaries/summarySlice';
import {
  toggleActionItemStatus,
  addActionItem,
} from '../../action-items/actionItemsSlice';
import { ThreeWaveformVisualizer } from '../../../components/visualizer/ThreeWaveformVisualizer';
import { MeetingProcessingBanner } from '../components/MeetingProcessingBanner';
import {
  Play,
  Pause,
  RotateCcw,
  Search,
  Sparkles,
  CheckCircle2,
  Circle,
  Plus,
  ArrowLeft,
  HelpCircle,
  Loader2,
  Calendar,
  Clock,
  Layers,
  ChevronRight,
} from 'lucide-react';

export const MeetingDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();

  const { activeMeeting, isDetailLoading } = useAppSelector((state) => state.meetings);
  const { currentTime, isPlaying, playbackRate, searchQuery } = useAppSelector(
    (state) => state.transcripts
  );
  const { isGenerating, activeTab } = useAppSelector(
    (state) => state.summaries
  );
  const { items: allActionItems } = useAppSelector((state) => state.actionItems);

  const [newTaskText, setNewTaskText] = useState('');
  const [newAssignee, setNewAssignee] = useState('');
  const [showAddAction, setShowAddAction] = useState(false);
  const [mediaDuration, setMediaDuration] = useState<number>(0);
  const [mediaError, setMediaError] = useState<string | null>(null);
  const mediaRef = useRef<HTMLMediaElement | null>(null);

  useEffect(() => {
    setMediaDuration(0);
    setMediaError(null);
    dispatch(setCurrentTime(0));
    if (id) {
      dispatch(fetchMeetingDetail(id));
    }
  }, [id, dispatch]);

  const meeting = activeMeeting;
  const mediaUrl = meeting?.audioUrl;
  const isVideoMedia = Boolean(
    meeting?.mimeType?.toLowerCase().startsWith('video/') ||
      /\.(mp4|mov|mkv|m4v)(\?|$)/i.test(meeting?.mediaFileName || mediaUrl || '')
  );
  const effectiveDuration =
    mediaDuration > 0 ? Math.round(mediaDuration) : meeting?.durationSeconds || 0;

  // Sync Redux isPlaying state with actual HTML5 audio/video element
  useEffect(() => {
    const el = mediaRef.current;
    if (!el || !mediaUrl) return;

    if (isPlaying) {
      const playPromise = el.play();
      if (playPromise && typeof playPromise.catch === 'function') {
        playPromise.catch(() => {
          dispatch(togglePlaying());
        });
      }
    } else if (!el.paused) {
      el.pause();
    }
  }, [isPlaying, mediaUrl, dispatch]);

  // Sync playback speed
  useEffect(() => {
    if (mediaRef.current) {
      mediaRef.current.playbackRate = playbackRate;
    }
  }, [playbackRate, mediaUrl]);

  const meetingActionItems = meeting
    ? allActionItems.filter((i) => i.meetingId === meeting.id).length > 0
      ? allActionItems.filter((i) => i.meetingId === meeting.id)
      : meeting.actionItems || []
    : [];

  const handleSeek = (seconds: number) => {
    const clamped = Math.max(0, effectiveDuration > 0 ? Math.min(seconds, effectiveDuration) : seconds);
    if (mediaRef.current) {
      mediaRef.current.currentTime = clamped;
    }
    dispatch(setCurrentTime(clamped));
  };

  const handleGenerateSummary = () => {
    if (!meeting) return;
    const transcriptText =
      meeting.transcript?.map((t) => `${t.speakerName}: ${t.text}`).join('\n') ||
      'No transcript available';

    dispatch(
      generateSummaryWithGemini({
        meetingId: meeting.id,
        transcriptText,
        meetingTitle: meeting.title,
        duration: `${Math.round(meeting.durationSeconds / 60)} minutes`,
      })
    );
  };

  const handleCreateAction = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTaskText.trim() || !meeting) return;

    dispatch(
      addActionItem({
        meetingId: meeting.id,
        task: newTaskText.trim(),
        assigneeName: newAssignee.trim() || 'Team Member',
        priority: 'high',
        dueDate: new Date(Date.now() + 86400000 * 3).toISOString().split('T')[0],
      })
    );

    setNewTaskText('');
    setNewAssignee('');
    setShowAddAction(false);
  };

  const formatTime = (secs: number) => {
    const m = Math.floor(secs / 60);
    const s = Math.floor(secs % 60);
    return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`;
  };

  if (isDetailLoading || !meeting) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-24 text-center text-xs text-slate-500 dark:text-slate-400 flex flex-col items-center justify-center gap-3">
        <Loader2 className="w-6 h-6 animate-spin text-[#0084FF]" />
        <span className="font-medium">Synthesizing audio session & neural transcript...</span>
      </div>
    );
  }

  const filteredTranscript = (meeting.transcript || []).filter((seg) => {
    if (!searchQuery) return true;
    return (
      seg.text.toLowerCase().includes(searchQuery.toLowerCase()) ||
      seg.speakerName.toLowerCase().includes(searchQuery.toLowerCase())
    );
  });

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      {/* Top Header & Breadcrumb Nav */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200/60 dark:border-slate-800/60">
        <div className="flex items-center gap-3.5">
          <button
            onClick={() => navigate('/app/meetings')}
            className="p-2 rounded-xl text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white glass-surface transition-all cursor-pointer"
            title="Back to meetings"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <div className="flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
              <span className="font-semibold uppercase tracking-wider text-[#0084FF] dark:text-[#60B1FF]">
                {meeting.type.replace('_', ' ')}
              </span>
              <span aria-hidden="true">·</span>
              <span className="font-mono tabular-nums flex items-center gap-1">
                <Calendar className="w-3 h-3 text-slate-400" />
                {new Date(meeting.date).toLocaleDateString(undefined, {
                  weekday: 'short',
                  month: 'short',
                  day: 'numeric',
                  year: 'numeric',
                })}
              </span>
            </div>
            <h1 className="font-display text-xl sm:text-2xl font-bold text-slate-900 dark:text-white mt-1 tracking-tight">
              {meeting.title}
            </h1>
          </div>
        </div>

        <div className="flex items-center gap-2.5 shrink-0">
          <button
            onClick={handleGenerateSummary}
            disabled={isGenerating}
            className="glass-btn-primary flex items-center gap-1.5 px-4 py-2.5 text-xs font-semibold disabled:opacity-50 cursor-pointer"
          >
            {isGenerating ? (
              <>
                <Loader2 className="w-3.5 h-3.5 animate-spin" />
                <span>Gemini Analyzing...</span>
              </>
            ) : (
              <>
                <Sparkles className="w-3.5 h-3.5 fill-current text-white" />
                <span>Regenerate Summary</span>
              </>
            )}
          </button>
        </div>
      </div>

      <MeetingProcessingBanner
        meetingId={meeting.id}
        onCompleted={() => dispatch(fetchMeetingDetail(meeting.id))}
      />

      {/* Flagship Three-Part Layout */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* ======================================================== */}
        {/* Left Column: Player & Transcript Navigator (7 cols)       */}
        {/* ======================================================== */}
        <div className="lg:col-span-7 space-y-6">
          {/* Audio / Video Player & Procedural 3D Visualizer Card */}
          <div className="glass-elevated p-5 space-y-4 rounded-2xl">
            {mediaUrl && isVideoMedia && (
              <div className="overflow-hidden rounded-xl border border-slate-200/40 dark:border-slate-800/40 bg-black">
                <video
                  ref={mediaRef as React.RefObject<HTMLVideoElement>}
                  src={mediaUrl}
                  controls
                  playsInline
                  preload="metadata"
                  onLoadedMetadata={(e) => {
                    const dur = e.currentTarget.duration;
                    if (Number.isFinite(dur) && dur > 0) {
                      setMediaDuration(dur);
                    }
                    e.currentTarget.playbackRate = playbackRate;
                  }}
                  onTimeUpdate={(e) => {
                    dispatch(setCurrentTime(Math.floor(e.currentTarget.currentTime)));
                  }}
                  onPlay={() => {
                    if (!isPlaying) dispatch(togglePlaying());
                  }}
                  onPause={() => {
                    if (isPlaying) dispatch(togglePlaying());
                  }}
                  onEnded={() => {
                    if (isPlaying) dispatch(togglePlaying());
                  }}
                  onError={() => setMediaError('Unable to load uploaded video stream. Try refreshing the page.')}
                  className="w-full max-h-[340px] object-contain"
                />
              </div>
            )}

            {mediaUrl && !isVideoMedia && (
              <audio
                ref={mediaRef as React.RefObject<HTMLAudioElement>}
                src={mediaUrl}
                preload="metadata"
                onLoadedMetadata={(e) => {
                  const dur = e.currentTarget.duration;
                  if (Number.isFinite(dur) && dur > 0) {
                    setMediaDuration(dur);
                  }
                  e.currentTarget.playbackRate = playbackRate;
                }}
                onTimeUpdate={(e) => {
                  dispatch(setCurrentTime(Math.floor(e.currentTarget.currentTime)));
                }}
                onPlay={() => {
                  if (!isPlaying) dispatch(togglePlaying());
                }}
                onPause={() => {
                  if (isPlaying) dispatch(togglePlaying());
                }}
                onEnded={() => {
                  if (isPlaying) dispatch(togglePlaying());
                }}
                onError={() => setMediaError('Unable to load uploaded audio stream. Try refreshing the page.')}
                className="hidden"
              />
            )}

            {/* Embedded 3D Waveform Canvas Container */}
            <div className="glass-recessed p-2 overflow-hidden rounded-xl border border-slate-200/40 dark:border-slate-800/40">
              <ThreeWaveformVisualizer
                isPlaying={isPlaying}
                playbackRate={playbackRate}
                currentTime={currentTime}
                className="h-44 sm:h-52 w-full rounded-lg"
              />
            </div>

            {mediaError && (
              <p className="text-xs text-rose-600 dark:text-rose-400">
                {mediaError}
              </p>
            )}

            {!mediaUrl && (
              <p className="text-[11px] text-slate-500 dark:text-slate-400">
                No uploaded audio or video stream linked to this meeting yet.
              </p>
            )}

            {/* Audio Timeline & Transport Controls */}
            <div className="space-y-3 pt-1">
              <div className="flex items-center justify-between text-xs font-mono tabular-nums text-slate-500 dark:text-slate-400">
                <span className="font-bold text-[#0084FF] dark:text-[#60B1FF]">{formatTime(currentTime)}</span>
                <span>{formatTime(effectiveDuration)}</span>
              </div>

              {/* Interactive Scrub Slider */}
              <div className="glass-recessed p-1.5 rounded-lg">
                <input
                  type="range"
                  min={0}
                  max={Math.max(1, effectiveDuration)}
                  value={Math.min(currentTime, Math.max(1, effectiveDuration))}
                  disabled={!mediaUrl}
                  onChange={(e) => handleSeek(Number(e.target.value))}
                  className="w-full h-2 bg-transparent accent-[#0084FF] cursor-pointer block disabled:opacity-50"
                />
              </div>

              {/* Player Buttons Bar */}
              <div className="flex flex-wrap items-center justify-between gap-2.5 pt-1">
                <div className="flex items-center gap-2.5">
                  <button
                    type="button"
                    disabled={!mediaUrl}
                    onClick={() => dispatch(togglePlaying())}
                    className="glass-btn-primary w-11 h-11 rounded-xl flex items-center justify-center transition-all cursor-pointer shadow-md disabled:opacity-50"
                    aria-label={isPlaying ? 'Pause playback' : 'Play audio'}
                    title={isPlaying ? 'Pause playback' : 'Play audio'}
                  >
                    {isPlaying ? <Pause className="w-4 h-4 fill-current text-white" /> : <Play className="w-4 h-4 fill-current text-white ml-0.5" />}
                  </button>

                  <button
                    type="button"
                    disabled={!mediaUrl}
                    onClick={() => handleSeek(Math.max(0, currentTime - 15))}
                    className="glass-surface min-h-[44px] min-w-[44px] p-2.5 flex items-center justify-center text-slate-600 dark:text-slate-300 hover:text-slate-900 dark:hover:text-white rounded-xl transition-colors cursor-pointer disabled:opacity-50"
                    aria-label="Rewind 15 seconds"
                    title="Rewind 15 seconds"
                  >
                    <RotateCcw className="w-4 h-4" />
                  </button>
                </div>

                {/* Speed Multipliers */}
                <div className="glass-recessed flex items-center gap-1 p-1 rounded-xl overflow-x-auto max-w-full">
                  {[0.75, 1.0, 1.25, 1.5, 2.0].map((rate) => (
                    <button
                      key={rate}
                      type="button"
                      onClick={() => dispatch(setPlaybackRate(rate))}
                      className={`min-h-[36px] px-2.5 py-1 text-[11px] font-mono tabular-nums rounded-lg transition-all cursor-pointer shrink-0 ${
                        playbackRate === rate
                          ? 'glass-surface text-[#0084FF] dark:text-[#60B1FF] font-bold shadow-xs'
                          : 'text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
                      }`}
                    >
                      {rate}x
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>

          {/* Transcript Section with Speaker Diarization */}
          <div className="glass-surface p-5 space-y-4 rounded-2xl">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-slate-200/60 dark:border-slate-800/60 pb-3">
              <div>
                <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
                  Synchronized Transcript
                </h2>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Click any segment or timestamp to seek playback directly
                </p>
              </div>

              {/* Transcript Search */}
              <div className="relative w-full sm:w-60">
                <Search className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => dispatch(setTranscriptSearch(e.target.value))}
                  placeholder="Filter dialogue..."
                  className="glass-recessed w-full pl-9 pr-3 py-1.5 text-xs text-slate-900 dark:text-white placeholder:text-slate-400 rounded-lg focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
                />
              </div>
            </div>

            {/* Transcript Chunks — Clean flat background for legibility as requested */}
            <div className="space-y-2.5 max-h-[480px] overflow-y-auto pr-2">
              {filteredTranscript.length === 0 ? (
                <div className="text-center py-10 text-xs text-slate-500 dark:text-slate-400">
                  {meeting.transcript && meeting.transcript.length > 0
                    ? 'No transcript segments match your search filter.'
                    : 'No transcript segments available yet. Once AI transcription completes, dialogue will appear here.'}
                </div>
              ) : (
                filteredTranscript.map((segment) => {
                const isActive =
                  currentTime >= segment.startTime && currentTime <= segment.endTime;

                return (
                  <div
                    key={segment.id}
                    onClick={() => handleSeek(segment.startTime)}
                    className={`p-3.5 rounded-xl transition-all cursor-pointer ${
                      isActive
                        ? 'bg-blue-50/80 dark:bg-blue-950/40 border border-[#0084FF]/40 shadow-xs'
                        : 'bg-white/60 dark:bg-slate-900/40 hover:bg-white dark:hover:bg-slate-900/70 border border-slate-200/50 dark:border-slate-800/50'
                    }`}
                  >
                    <div className="flex items-center justify-between mb-1.5 text-xs">
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-slate-900 dark:text-white">
                          {segment.speakerName}
                        </span>
                        {segment.isImportant && (
                          <span className="text-[10px] text-[#0084FF] dark:text-[#60B1FF] font-semibold px-2 py-0.5 rounded-md bg-[#0084FF]/10 dark:bg-[#0084FF]/20">
                            Key Insight
                          </span>
                        )}
                      </div>
                      <span className="font-mono tabular-nums text-[11px] text-[#0084FF] dark:text-[#60B1FF] font-medium">
                        {formatTime(segment.startTime)}
                      </span>
                    </div>
                    <p className="text-xs leading-relaxed text-slate-700 dark:text-slate-200 font-sans">
                      {segment.text}
                    </p>
                  </div>
                );
                })
              )}
            </div>
          </div>
        </div>

        {/* ======================================================== */}
        {/* Right Column: AI Summary & Action Items (5 cols)          */}
        {/* ======================================================== */}
        <div className="lg:col-span-5 space-y-6">
          {/* AI Structured Summary Panel */}
          <div className="glass-elevated p-5 space-y-4 rounded-2xl">
            <div className="flex items-center justify-between border-b border-slate-200/60 dark:border-slate-800/60 pb-3">
              <div className="flex items-center gap-2">
                <Sparkles className="w-4 h-4 text-[#0084FF]" />
                <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
                  AI Meeting Intelligence
                </h2>
              </div>
              <span className="text-[11px] text-slate-500 dark:text-slate-400 font-medium">
                Auto Summary
              </span>
            </div>

            {/* Summary Tabs */}
            <div className="glass-recessed flex items-center gap-1 p-1 rounded-xl overflow-x-auto max-w-full">
              {(
                [
                  { id: 'summary', label: 'Brief' },
                  { id: 'decisions', label: 'Decisions' },
                  { id: 'keypoints', label: 'Key Points' },
                  { id: 'questions', label: 'Questions' },
                ] as const
              ).map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => dispatch(setActiveSummaryTab(tab.id))}
                  className={`flex-1 min-h-[40px] px-2.5 py-1.5 text-xs font-semibold rounded-lg transition-all whitespace-nowrap text-center cursor-pointer ${
                    activeTab === tab.id
                      ? 'glass-surface text-[#0084FF] dark:text-[#60B1FF] shadow-xs'
                      : 'text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            {/* Summary Content Body */}
            <div className="bg-white/70 dark:bg-slate-900/60 rounded-xl p-4 min-h-[190px] text-xs leading-relaxed border border-slate-200/50 dark:border-slate-800/50">
              {activeTab === 'summary' && (
                <div className="space-y-2">
                  <p className="font-sans text-xs text-slate-800 dark:text-slate-200 leading-relaxed font-normal">
                    {meeting.summary?.executiveSummary ||
                      'No executive summary generated yet. Click "Regenerate Summary" to analyze with Gemini 3.8 Flash.'}
                  </p>
                </div>
              )}

              {activeTab === 'decisions' && (
                <ul className="space-y-2.5">
                  {meeting.summary?.decisions && meeting.summary.decisions.length > 0 ? (
                    meeting.summary.decisions.map((dec, idx) => (
                      <li
                        key={idx}
                        className="flex items-start gap-2.5 text-slate-800 dark:text-slate-200"
                      >
                        <span className="font-mono font-bold text-[#0084FF] dark:text-[#60B1FF] shrink-0">
                          {(idx + 1).toString().padStart(2, '0')}.
                        </span>
                        <span className="font-medium">{dec}</span>
                      </li>
                    ))
                  ) : (
                    <li className="text-slate-500 dark:text-slate-400">
                      No formal decisions registered for this session.
                    </li>
                  )}
                </ul>
              )}

              {activeTab === 'keypoints' && (
                <ul className="space-y-2.5">
                  {meeting.summary?.keyPoints && meeting.summary.keyPoints.length > 0 ? (
                    meeting.summary.keyPoints.map((pt, idx) => (
                      <li key={idx} className="flex items-start gap-2 text-slate-800 dark:text-slate-200">
                        <span className="text-[#0084FF] dark:text-[#60B1FF] font-bold text-base leading-none shrink-0">·</span>
                        <span>{pt}</span>
                      </li>
                    ))
                  ) : (
                    <li className="text-slate-500 dark:text-slate-400">
                      No key points extracted yet.
                    </li>
                  )}
                </ul>
              )}

              {activeTab === 'questions' && (
                <ul className="space-y-2.5">
                  {meeting.summary?.questionsRaised && meeting.summary.questionsRaised.length > 0 ? (
                    meeting.summary.questionsRaised.map((q, idx) => (
                      <li key={idx} className="flex items-start gap-2.5 text-slate-800 dark:text-slate-200">
                        <HelpCircle className="w-4 h-4 text-amber-500 shrink-0 mt-0.5" />
                        <span>{q}</span>
                      </li>
                    ))
                  ) : (
                    <li className="text-slate-500 dark:text-slate-400">
                      No unresolved questions flagged.
                    </li>
                  )}
                </ul>
              )}
            </div>
          </div>

          {/* Action Items Panel */}
          <div className="glass-surface p-5 space-y-4 rounded-2xl">
            <div className="flex items-center justify-between border-b border-slate-200/60 dark:border-slate-800/60 pb-3">
              <div>
                <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
                  Action Items & Deliverables
                </h2>
                <div className="text-[11px] text-slate-500 dark:text-slate-400 font-mono tabular-nums">
                  {meetingActionItems.filter((i) => i.status === 'completed').length} /{' '}
                  {meetingActionItems.length} Completed
                </div>
              </div>

              <button
                onClick={() => setShowAddAction(!showAddAction)}
                className="glass-surface p-1.5 text-[#0084FF] dark:text-[#60B1FF] rounded-lg transition-colors cursor-pointer"
                title="Add task"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>

            {/* Inline Add Action Form */}
            {showAddAction && (
              <form
                onSubmit={handleCreateAction}
                className="glass-recessed p-3.5 space-y-2.5 rounded-xl"
              >
                <input
                  type="text"
                  value={newTaskText}
                  onChange={(e) => setNewTaskText(e.target.value)}
                  placeholder="Task deliverable description..."
                  className="glass-surface w-full px-3 py-2 text-xs text-slate-900 dark:text-white rounded-lg focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
                />
                <div className="flex items-center gap-2">
                  <input
                    type="text"
                    value={newAssignee}
                    onChange={(e) => setNewAssignee(e.target.value)}
                    placeholder="Assignee name..."
                    className="glass-surface flex-1 px-3 py-2 text-xs text-slate-900 dark:text-white rounded-lg focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
                  />
                  <button
                    type="submit"
                    className="glass-btn-primary px-3.5 py-2 text-xs font-semibold whitespace-nowrap cursor-pointer"
                  >
                    Add
                  </button>
                </div>
              </form>
            )}

            {/* Action Items List */}
            <div className="space-y-2">
              {meetingActionItems.length === 0 ? (
                <div className="text-center py-6 text-xs text-slate-500 dark:text-slate-400">
                  No action items assigned for this session.
                </div>
              ) : (
                meetingActionItems.map((item) => (
                  <div
                    key={item.id}
                    className="bg-white/60 dark:bg-slate-900/40 border border-slate-200/50 dark:border-slate-800/50 rounded-xl flex items-start gap-2.5 p-3 transition-all hover:border-[#0084FF]/30"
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
                      className="mt-0.5 text-slate-400 hover:text-emerald-500 transition-colors shrink-0 cursor-pointer"
                    >
                      {item.status === 'completed' ? (
                        <CheckCircle2 className="w-4 h-4 text-emerald-500" />
                      ) : (
                        <Circle className="w-4 h-4" />
                      )}
                    </button>
                    <div className="flex-1 min-w-0">
                      <p
                        className={`text-xs ${
                          item.status === 'completed'
                            ? 'line-through text-slate-400 dark:text-slate-500'
                            : 'text-slate-900 dark:text-white font-medium'
                        }`}
                      >
                        {item.task}
                      </p>
                      <div className="flex items-center gap-2 text-[10px] text-slate-500 dark:text-slate-400 mt-1 font-mono">
                        <span className="font-semibold text-[#0084FF] dark:text-[#60B1FF]">{item.assigneeName}</span>
                        <span aria-hidden="true">·</span>
                        <span>Due {item.dueDate}</span>
                      </div>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
