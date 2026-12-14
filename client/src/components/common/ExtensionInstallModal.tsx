import React, { useState } from 'react';
import {
  X,
  Download,
  ExternalLink,
  Copy,
  Check,
  FolderOpen,
  Puzzle,
  ToggleRight,
} from 'lucide-react';

const EXTENSION_GITHUB_FOLDER_URL =
  'https://github.com/satyajitmishra-dev/standnote-2.0/tree/main/standnote-extension';
const EXTENSION_ZIP_DOWNLOAD_URL =
  'https://github.com/satyajitmishra-dev/standnote-2.0/raw/main/standnote-extension/standnote-extension-v0.1.0.zip';

export const EXTENSION_GUIDE_DISMISSED_KEY = 'standnote_ext_guide_dismissed';
export const EXTENSION_GUIDE_SHOW_FLAG = 'standnote_show_ext_guide';

interface ExtensionInstallModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const ExtensionInstallModal: React.FC<ExtensionInstallModalProps> = ({
  isOpen,
  onClose,
}) => {
  const [copiedUrl, setCopiedUrl] = useState(false);
  const [dontShowAgain, setDontShowAgain] = useState<boolean>(() => {
    try {
      return localStorage.getItem(EXTENSION_GUIDE_DISMISSED_KEY) === 'true';
    } catch {
      return false;
    }
  });

  if (!isOpen) return null;

  const handleCopyChromeUrl = async () => {
    try {
      await navigator.clipboard.writeText('chrome://extensions');
      setCopiedUrl(true);
      setTimeout(() => setCopiedUrl(false), 2000);
    } catch {
      // Clipboard fallback ignored if blocked
    }
  };

  const handleClose = () => {
    try {
      if (dontShowAgain) {
        localStorage.setItem(EXTENSION_GUIDE_DISMISSED_KEY, 'true');
      } else {
        localStorage.removeItem(EXTENSION_GUIDE_DISMISSED_KEY);
      }
    } catch {
      // ignore storage errors
    }
    onClose();
  };

  const steps = [
    {
      num: 1,
      title: 'Download the Extension ZIP',
      desc: 'Download standnote-extension-v0.1.0.zip directly or open the GitHub folder.',
      icon: Download,
    },
    {
      num: 2,
      title: 'Extract the ZIP File',
      desc: 'Right-click the downloaded ZIP → Extract All... into a permanent folder (e.g., standnote-extension).',
      icon: FolderOpen,
    },
    {
      num: 3,
      title: 'Open chrome://extensions & Enable Developer Mode',
      desc: 'Paste chrome://extensions into Chrome’s address bar and switch Developer mode ON (top right).',
      icon: ToggleRight,
    },
    {
      num: 4,
      title: 'Click "Load unpacked" & Select the Extracted Folder',
      desc: 'Select the folder containing manifest.json, pin StandNote to your Chrome toolbar, and sign in.',
      icon: Puzzle,
    },
  ];

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-md">
      <div className="glass-elevated relative w-full max-w-lg rounded-2xl overflow-hidden shadow-2xl border border-white/20 dark:border-white/10">
        {/* Header */}
        <div className="px-6 py-4 border-b border-slate-200/60 dark:border-slate-800/60 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-[#0084FF] to-[#319AFF] text-white flex items-center justify-center shadow-md">
              <Puzzle className="w-4.5 h-4.5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-[#171B2B] dark:text-[#F8FAFC]">
                Install StandNote Chrome Extension
              </h2>
              <p className="text-xs text-[#667085] dark:text-[#94A3B8]">
                Capture Google Meet audio and auto-generate AI meeting notes
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={handleClose}
            aria-label="Close extension guide"
            className="p-1.5 rounded-xl text-[#667085] hover:text-[#171B2B] dark:hover:text-white glass-surface transition-colors cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Body */}
        <div className="p-6 space-y-4">
          {/* Quick Action Buttons */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <a
              href={EXTENSION_ZIP_DOWNLOAD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="glass-btn-primary px-4 py-2.5 text-xs font-semibold flex items-center justify-center gap-2 rounded-xl"
            >
              <Download className="w-3.5 h-3.5" />
              <span>Download Extension ZIP</span>
            </a>

            <a
              href={EXTENSION_GITHUB_FOLDER_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="glass-surface px-4 py-2.5 text-xs font-semibold text-[#171B2B] dark:text-[#F8FAFC] hover:border-[#0084FF]/40 flex items-center justify-center gap-2 rounded-xl transition-colors"
            >
              <span>Open GitHub Folder</span>
              <ExternalLink className="w-3.5 h-3.5 text-[#0084FF]" />
            </a>
          </div>

          {/* 4-Step Guide */}
          <div className="space-y-2.5">
            {steps.map((step) => {
              const Icon = step.icon;
              return (
                <div
                  key={step.num}
                  className="glass-recessed rounded-xl p-3 flex items-start gap-3"
                >
                  <div className="w-6 h-6 rounded-lg bg-[#0084FF]/15 text-[#0084FF] font-bold text-xs flex items-center justify-center shrink-0 mt-0.5">
                    {step.num}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-1.5">
                      <Icon className="w-3.5 h-3.5 text-[#0084FF] shrink-0" />
                      <h3 className="text-xs font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
                        {step.title}
                      </h3>
                    </div>
                    <p className="text-[11px] text-[#667085] dark:text-[#94A3B8] mt-0.5 leading-relaxed">
                      {step.desc}
                    </p>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Copy chrome://extensions helper */}
          <div className="glass-recessed rounded-xl px-3.5 py-2.5 flex items-center justify-between gap-2">
            <code className="text-[11px] font-mono text-[#171B2B] dark:text-[#F8FAFC]">
              chrome://extensions
            </code>
            <button
              type="button"
              onClick={handleCopyChromeUrl}
              className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-[#0084FF]/10 text-[#0084FF] hover:bg-[#0084FF]/20 text-[11px] font-semibold transition-colors cursor-pointer"
            >
              {copiedUrl ? (
                <>
                  <Check className="w-3 h-3" />
                  <span>Copied!</span>
                </>
              ) : (
                <>
                  <Copy className="w-3 h-3" />
                  <span>Copy URL</span>
                </>
              )}
            </button>
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-3.5 border-t border-slate-200/60 dark:border-slate-800/60 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <label className="inline-flex items-center gap-2 text-xs text-[#667085] dark:text-[#94A3B8] cursor-pointer select-none">
            <input
              type="checkbox"
              checked={dontShowAgain}
              onChange={(e) => setDontShowAgain(e.target.checked)}
              className="rounded border-slate-300 text-[#0084FF] focus:ring-[#0084FF]"
            />
            <span>Don&apos;t show automatically on login</span>
          </label>

          <button
            type="button"
            onClick={handleClose}
            className="glass-btn-primary px-5 py-2 text-xs font-semibold rounded-xl cursor-pointer"
          >
            Got it, Continue
          </button>
        </div>
      </div>
    </div>
  );
};
