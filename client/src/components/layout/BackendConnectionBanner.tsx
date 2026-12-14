import React, { useState, useEffect } from 'react';
import { useAppSelector } from '../../app/hooks';
import { WifiOff, X } from 'lucide-react';

export const BackendConnectionBanner: React.FC = () => {
  const { isBackendOnline } = useAppSelector((state) => state.settings);
  const [dismissed, setDismissed] = useState(false);

  useEffect(() => {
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
            <WifiOff className="w-3.5 h-3.5" />
          </span>
          <span className="font-semibold text-[#60B1FF]">Connection Notice:</span>
          <span className="text-[#94A3B8]">
            Reconnecting to StandNote workspace services. Please check your network connection if this persists.
          </span>
        </div>

        <button
          type="button"
          onClick={() => setDismissed(true)}
          aria-label="Dismiss connection notice"
          className="text-white/70 hover:text-white p-1 rounded transition-colors cursor-pointer shrink-0"
        >
          <X className="w-3.5 h-3.5" />
        </button>
      </div>
    </div>
  );
};
