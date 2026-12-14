import React from 'react';
import { useNavigate, NavLink } from 'react-router-dom';
import { ArrowLeft, Home, FileQuestion } from 'lucide-react';

export const NotFoundPage: React.FC = () => {
  const navigate = useNavigate();

  return (
    <div className="min-h-screen flex items-center justify-center p-6 text-center bg-white dark:bg-[#0B101E] text-[#171B2B] dark:text-[#F8FAFC] relative overflow-hidden">
      {/* Ambient Lighting */}
      <div
        className="absolute w-96 h-96 rounded-full opacity-30 dark:opacity-20 blur-[110px] pointer-events-none"
        style={{
          background: 'radial-gradient(circle, #319AFF 0%, rgba(0, 132, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />

      <div className="max-w-md w-full glass-elevated rounded-2xl p-8 shadow-2xl border border-black/5 dark:border-white/10 space-y-5 relative z-10">
        <div className="w-14 h-14 mx-auto rounded-2xl bg-[#0084FF]/10 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center border border-[#0084FF]/20 shadow-sm">
          <FileQuestion className="w-7 h-7" />
        </div>

        <div>
          <span className="text-[11px] font-mono font-bold uppercase tracking-wider text-[#0084FF] dark:text-[#60B1FF]">
            404 · Page Not Found
          </span>
          <h1 className="font-heading text-2xl sm:text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-1.5">
            Lost in transcription?
          </h1>
          <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] mt-2 leading-relaxed">
            The page you requested does not exist or has been relocated to another workspace route.
          </p>
        </div>

        <div className="pt-2 flex items-center justify-center gap-3">
          <button
            onClick={() => navigate(-1)}
            className="glass-btn-secondary flex items-center gap-1.5 px-4 py-2.5 text-xs font-semibold"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Go Back</span>
          </button>
          <NavLink
            to="/"
            className="glass-btn-primary flex items-center gap-1.5 px-4 py-2.5 text-xs font-semibold"
          >
            <Home className="w-4 h-4" />
            <span>Home</span>
          </NavLink>
        </div>
      </div>
    </div>
  );
};
