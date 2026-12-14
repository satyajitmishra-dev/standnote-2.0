import React, { useState, useEffect } from 'react';
import { useAppSelector } from '../../app/hooks';
import { Server, X, ExternalLink } from 'lucide-react';

export const BackendConnectionBanner: React.FC = () => {
  const { isBackendOnline, backendUrl } = useAppSelector((state) => state.settings);
  const [dismissed, setDismissed] = useState(false);

  useEffect(() => {
    // Reset dismissal if status turns offline again
    if (!isBackendOnline) {
      setDismissed(false);
    }
  }, [isBackendOnline]);

  if (isBackendOnline || dismissed) {
    return null;
  }

  return (
    <div className="relative z-40 bg-[#171B2B] text-white border-b border-black/10 px-4 py-2.5 text-xs transition-colors">
      <div className="max-w-7xl mx-auto flex items-center justify-between gap-4">
        <div className="flex items-center gap-2.5">
          <span className="p-1 rounded bg-[#0084FF]/20 text-[#60B1FF]">
            <Server className="w-3.5 h-3.5" />
          </span>
          <span className="font-semibold text-[#60B1FF]">Backend Service:</span>
          <span className="text-[#94A3B8]">
            Connecting to endpoint <code className="bg-black/30 px-1.5 py-0.5 rounded font-mono text-[11px] text-[#60B1FF]">{backendUrl}</code>. Live session and server-authoritative RBAC active.
          </span>
        </div>

        <div className="flex items-center gap-3 shrink-0">
          <button
            onClick={() => setDismissed(true)}
            aria-label="Dismiss banner"
            className="text-white/70 hover:text-white p-1 rounded transition-colors"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>
    </div>
  );
};
