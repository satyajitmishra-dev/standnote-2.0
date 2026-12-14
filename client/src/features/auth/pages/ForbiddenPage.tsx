import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldAlert, ArrowLeft, Home } from 'lucide-react';

export const ForbiddenPage: React.FC = () => {
  const navigate = useNavigate();

  return (
    <div className="min-h-[70vh] flex items-center justify-center p-6 text-center">
      <div className="max-w-md w-full glass-elevated rounded-2xl p-8 shadow-2xl border border-black/5 dark:border-white/10 space-y-5">
        <div className="w-14 h-14 mx-auto rounded-2xl bg-[#DC2626]/10 text-[#DC2626] flex items-center justify-center border border-[#DC2626]/20 shadow-sm">
          <ShieldAlert className="w-7 h-7" />
        </div>

        <div>
          <span className="text-[11px] font-mono font-bold uppercase tracking-wider text-[#DC2626]">
            403 · Access Restricted
          </span>
          <h1 className="font-heading text-2xl sm:text-3xl font-bold text-[#171B2B] dark:text-[#F8FAFC] mt-1.5">
            Permission Required
          </h1>
          <p className="text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] mt-2 leading-relaxed">
            Your current account role does not possess the permissions required to access this organization panel or resource.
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
          <button
            onClick={() => navigate('/app')}
            className="glass-btn-primary flex items-center gap-1.5 px-4 py-2.5 text-xs font-semibold"
          >
            <Home className="w-4 h-4" />
            <span>Workspace Home</span>
          </button>
        </div>
      </div>
    </div>
  );
};
