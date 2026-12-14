import React, { useState, useRef } from 'react';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import {
  closeUploadModal,
  setUploadProgress,
  setUploadState,
  setUploadedMeetingId,
} from '../uploadSlice';
import { uploadService } from '../services/uploadService';
import { fetchMeetingDetail, fetchMeetings } from '../../meetings/slices/meetingsSlice';
import { X, UploadCloud, FileAudio, AlertCircle, CheckCircle, Loader2 } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

export const UploadModal: React.FC = () => {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { isModalOpen, isUploading, progress, error, uploadedMeetingId } = useAppSelector(
    (state) => state.uploads
  );
  const activeOrgId = useAppSelector((state) => state.auth.activeOrgId);

  const [dragActive, setDragActive] = useState(false);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [meetingTitle, setMeetingTitle] = useState('');
  const [meetingType, setMeetingType] = useState('architecture');
  const [upgradePrompt, setUpgradePrompt] = useState<{
    recommendedPlan?: string;
    actionUrl?: string;
  } | null>(null);
  const abortControllerRef = useRef<AbortController | null>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  if (!isModalOpen) return null;

  const handleDrag = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === 'dragenter' || e.type === 'dragover') {
      setDragActive(true);
    } else if (e.type === 'dragleave') {
      setDragActive(false);
    }
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      handleFileSelected(e.dataTransfer.files[0]);
    }
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      handleFileSelected(e.target.files[0]);
    }
  };

  const handleFileSelected = (file: File) => {
    const validation = uploadService.validateFile(file);
    if (!validation.isValid) {
      dispatch(setUploadState({ isUploading: false, error: validation.error }));
      return;
    }
    setSelectedFile(file);
    if (!meetingTitle) {
      const cleanName = file.name
        .replace(/\.[^/.]+$/, '')
        .replace(/[-_]/g, ' ')
        .replace(/\b\w/g, (c) => c.toUpperCase());
      setMeetingTitle(cleanName);
    }
  };

  const handleStartUpload = async () => {
    if (!selectedFile) return;

    abortControllerRef.current = new AbortController();
    setUpgradePrompt(null);
    dispatch(setUploadState({ isUploading: true, error: null }));

    try {
      const result = await uploadService.uploadRecording({
        file: selectedFile,
        title: meetingTitle || selectedFile.name,
        type: meetingType,
        signal: abortControllerRef.current.signal,
        onProgress: (percent) => dispatch(setUploadProgress(percent)),
      });

      // Set the uploaded meeting ID and refresh meeting + meetings list
      dispatch(setUploadedMeetingId(result.meetingId));
      dispatch(fetchMeetingDetail(result.meetingId));
      if (activeOrgId) {
        dispatch(fetchMeetings(activeOrgId));
      }
    } catch (err: any) {
      if (err?.name === 'CanceledError' || err?.name === 'AbortError' || err?.message === 'canceled') {
        dispatch(setUploadState({ isUploading: false, error: 'Upload was canceled.' }));
      } else {
        if (err?.upgradeAvailable || err?.recommendedPlan || err?.errorCode === 'STORAGE_LIMIT_EXCEEDED' || err?.errorCode === 'FILE_SIZE_LIMIT_EXCEEDED') {
          setUpgradePrompt({
            recommendedPlan: err?.recommendedPlan,
            actionUrl: err?.actionUrl || '/billing/plans',
          });
        }
        dispatch(setUploadState({ isUploading: false, error: err?.message || 'Upload failed.' }));
      }
    }
  };

  const handleCancel = () => {
    if (abortControllerRef.current) {
      abortControllerRef.current.abort();
    }
    setSelectedFile(null);
    setMeetingTitle('');
    dispatch(closeUploadModal());
  };

  const handleNavigateToMeeting = () => {
    if (!uploadedMeetingId) return;
    const targetId = uploadedMeetingId;
    setSelectedFile(null);
    setMeetingTitle('');
    dispatch(closeUploadModal());
    navigate(`/app/meetings/${targetId}`);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-md">
      <div className="glass-elevated relative w-full max-w-lg rounded-2xl overflow-hidden shadow-2xl border border-white/20 dark:border-white/10 animate-in fade-in zoom-in-95 duration-150">
        {/* Header */}
        <div className="px-6 py-4.5 border-b border-slate-200/60 dark:border-slate-800/60 flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">
              Upload Meeting Recording
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Audio &amp; video recordings (plan limit: 100 MB – 5 GB)
            </p>
          </div>
          <button
            onClick={handleCancel}
            aria-label="Close modal"
            className="p-1.5 rounded-xl text-slate-400 hover:text-slate-700 dark:hover:text-white glass-surface transition-colors cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 space-y-4">
          {error && (
            <div className="p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-600 dark:text-rose-400 text-xs space-y-2">
              <div className="flex items-center gap-2">
                <AlertCircle className="w-4 h-4 shrink-0" />
                <span>{error}</span>
              </div>
              {upgradePrompt && (
                <div className="flex items-center gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => {
                      dispatch(closeUploadModal());
                      navigate(
                        upgradePrompt.recommendedPlan
                          ? `/billing/plans?recommended=${upgradePrompt.recommendedPlan}`
                          : upgradePrompt.actionUrl || '/billing/plans'
                      );
                    }}
                    className="px-3 py-1.5 rounded-lg bg-[#0084FF] text-white font-semibold text-[11px] hover:bg-[#319AFF] cursor-pointer"
                  >
                    {upgradePrompt.recommendedPlan
                      ? `Upgrade to ${upgradePrompt.recommendedPlan}`
                      : 'Upgrade Plan'}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      dispatch(closeUploadModal());
                      navigate('/settings/billing');
                    }}
                    className="px-3 py-1.5 rounded-lg border border-rose-500/30 font-semibold text-[11px] cursor-pointer"
                  >
                    Manage Storage
                  </button>
                </div>
              )}
            </div>
          )}

          {uploadedMeetingId ? (
            <div className="text-center py-6 space-y-3">
              <div className="w-12 h-12 mx-auto rounded-full bg-emerald-500/10 text-emerald-500 flex items-center justify-center">
                <CheckCircle className="w-6 h-6" />
              </div>
              <div>
                <h3 className="text-sm font-semibold text-slate-900 dark:text-white">
                  Recording Uploaded &amp; AI Pipeline Started
                </h3>
                <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 max-w-xs mx-auto">
                  Transcription, Gemini summary, decisions, and action items are processing automatically.
                </p>
              </div>
              <button
                type="button"
                onClick={handleNavigateToMeeting}
                className="glass-btn-primary min-h-[44px] mt-2 px-5 py-2.5 text-xs font-semibold cursor-pointer"
              >
                Open Meeting Workspace
              </button>
            </div>
          ) : (
            <>
              {/* Drag Drop Area */}
              <div
                onDragEnter={handleDrag}
                onDragLeave={handleDrag}
                onDragOver={handleDrag}
                onDrop={handleDrop}
                onClick={() => fileInputRef.current?.click()}
                className={`glass-recessed p-6 text-center cursor-pointer transition-all rounded-xl border-2 border-dashed ${
                  dragActive
                    ? 'border-[#0084FF] bg-[#0084FF]/10'
                    : 'border-slate-300 dark:border-slate-700 hover:border-[#0084FF]'
                }`}
              >
                <input
                  ref={fileInputRef}
                  type="file"
                  accept=".mp3,.wav,.m4a,.mp4,.ogg,.webm"
                  onChange={handleFileChange}
                  className="hidden"
                />
                <div className="glass-surface w-12 h-12 mx-auto flex items-center justify-center text-[#0084FF] rounded-xl mb-2.5 shadow-xs">
                  <UploadCloud className="w-6 h-6" />
                </div>
                {selectedFile ? (
                  <div className="space-y-1">
                    <p className="text-xs font-semibold text-slate-900 dark:text-white flex items-center justify-center gap-1.5">
                      <FileAudio className="w-3.5 h-3.5 text-[#0084FF]" />
                      <span className="truncate max-w-[280px]">{selectedFile.name}</span>
                    </p>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 font-mono tabular-nums">
                      {(selectedFile.size / (1024 * 1024)).toFixed(2)} MB · Click to choose different file
                    </p>
                  </div>
                ) : (
                  <div>
                    <p className="text-xs font-medium text-slate-900 dark:text-white">
                      Click to browse or drag and drop audio
                    </p>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">
                      MP3, WAV, M4A, MP4, WebM (up to plan limit: 100 MB – 5 GB)
                    </p>
                  </div>
                )}
              </div>

              {/* Form Inputs */}
              <div className="space-y-3">
                <div>
                  <label className="block text-xs font-medium text-slate-600 dark:text-slate-400 mb-1.5">
                    Meeting Title
                  </label>
                  <input
                    type="text"
                    value={meetingTitle}
                    onChange={(e) => setMeetingTitle(e.target.value)}
                    placeholder="e.g. Q4 Executive Strategy Session"
                    disabled={isUploading}
                    className="glass-recessed w-full px-3.5 py-2.5 text-xs text-slate-900 dark:text-white rounded-xl focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-medium text-slate-600 dark:text-slate-400 mb-1.5">
                    Meeting Category
                  </label>
                  <select
                    value={meetingType}
                    onChange={(e) => setMeetingType(e.target.value)}
                    disabled={isUploading}
                    className="glass-recessed w-full px-3.5 py-2.5 text-xs font-medium text-slate-900 dark:text-white rounded-xl cursor-pointer focus:outline-none focus:ring-1 focus:ring-[#0084FF]"
                  >
                    <option value="architecture" className="bg-white dark:bg-slate-900">Architecture & Systems</option>
                    <option value="standup" className="bg-white dark:bg-slate-900">Engineering Standup</option>
                    <option value="executive" className="bg-white dark:bg-slate-900">Executive & Strategy</option>
                    <option value="sprint_planning" className="bg-white dark:bg-slate-900">Sprint Planning</option>
                    <option value="1-on-1" className="bg-white dark:bg-slate-900">1-on-1 Sync</option>
                    <option value="client" className="bg-white dark:bg-slate-900">Client & Partner</option>
                  </select>
                </div>
              </div>

              {/* Upload Progress Bar */}
              {isUploading && (
                <div className="space-y-1.5 pt-2">
                  <div className="flex items-center justify-between text-xs font-medium">
                    <span className="flex items-center gap-1.5 text-[#0084FF]">
                      <Loader2 className="w-3.5 h-3.5 animate-spin" />
                      <span>
                        {selectedFile && selectedFile.size > 10 * 1024 * 1024
                          ? 'Uploading in parallel directly to cloud storage...'
                          : 'Uploading recording...'}
                      </span>
                    </span>
                    <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400">
                      {progress}%
                    </span>
                  </div>
                  <div className="glass-recessed w-full h-2 p-0.5 rounded-full overflow-hidden">
                    <div
                      className="h-full bg-gradient-to-r from-[#0084FF] to-[#319AFF] rounded-full transition-all duration-150"
                      style={{ width: `${progress}%` }}
                    />
                  </div>
                </div>
              )}
            </>
          )}
        </div>

        {/* Footer */}
        {!uploadedMeetingId && (
          <div className="px-6 py-3.5 border-t border-slate-200/60 dark:border-slate-800/60 flex items-center justify-end gap-3">
            <button
              onClick={handleCancel}
              className="glass-surface px-4 py-2 text-xs font-medium text-slate-600 dark:text-slate-400 rounded-xl hover:text-slate-900 cursor-pointer"
            >
              Cancel
            </button>
            <button
              onClick={handleStartUpload}
              disabled={!selectedFile || isUploading}
              className="glass-btn-primary px-4 py-2 text-xs font-semibold flex items-center gap-1.5 disabled:opacity-50 disabled:pointer-events-none cursor-pointer"
            >
              {isUploading ? (
                <>
                  <Loader2 className="w-3.5 h-3.5 animate-spin" />
                  <span>Processing...</span>
                </>
              ) : (
                <span>Start Ingestion</span>
              )}
            </button>
          </div>
        )}
      </div>
    </div>
  );
};
