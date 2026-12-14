import React, { useEffect, useState } from 'react';
import { Outlet, NavLink } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import { fetchMeetings, fetchMeetingStats } from '../../features/meetings/slices/meetingsSlice';
import { fetchActionItems } from '../../features/action-items/actionItemsSlice';
import { setBackendStatus, syncSystemTheme } from '../../features/settings/settingsSlice';
import { TopNav } from './TopNav';
import { Sidebar } from './Sidebar';
import { BackendConnectionBanner } from './BackendConnectionBanner';
import { UploadModal } from '../../features/uploads/components/UploadModal';
import {
  ExtensionInstallModal,
  EXTENSION_GUIDE_DISMISSED_KEY,
  EXTENSION_GUIDE_SHOW_FLAG,
} from '../common/ExtensionInstallModal';
import { LayoutDashboard, CalendarDays, CheckSquare, Sparkles, Settings, Building2, ShieldAlert } from 'lucide-react';

export const DashboardLayout: React.FC = () => {
  const dispatch = useAppDispatch();
  const { themeMode } = useAppSelector((state) => state.settings);
  const { activeOrgId } = useAppSelector((state) => state.auth);
  const [isExtensionModalOpen, setIsExtensionModalOpen] = useState(false);

  useEffect(() => {
    const shouldShow = sessionStorage.getItem(EXTENSION_GUIDE_SHOW_FLAG) === '1';
    const isDismissed = localStorage.getItem(EXTENSION_GUIDE_DISMISSED_KEY) === 'true';
    if (shouldShow) {
      sessionStorage.removeItem(EXTENSION_GUIDE_SHOW_FLAG);
      if (!isDismissed) {
        setIsExtensionModalOpen(true);
      }
    }

    const handleOpenGuide = () => setIsExtensionModalOpen(true);
    window.addEventListener('standnote_open_ext_guide', handleOpenGuide);
    return () => {
      window.removeEventListener('standnote_open_ext_guide', handleOpenGuide);
    };
  }, []);

  useEffect(() => {
    // Re-fetch data on mount and whenever active organization changes
    dispatch(fetchMeetings(activeOrgId));
    dispatch(fetchMeetingStats());
    dispatch(fetchActionItems());
  }, [dispatch, activeOrgId]);

  useEffect(() => {
    // 3. System Theme Preference Listener (Auto Mode)
    const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
    const handleThemeChange = () => {
      dispatch(syncSystemTheme());
    };

    if (mediaQuery.addEventListener) {
      mediaQuery.addEventListener('change', handleThemeChange);
    } else {
      mediaQuery.addListener(handleThemeChange);
    }

    // 4. Backend status event listener
    const handleBackendStatus = (e: any) => {
      if (e.detail) {
        dispatch(
          setBackendStatus({
            isOnline: Boolean(e.detail.isOnline),
            lastPing: e.detail.lastPing,
          })
        );
      }
    };

    window.addEventListener('standnote_backend_status', handleBackendStatus);

    return () => {
      if (mediaQuery.removeEventListener) {
        mediaQuery.removeEventListener('change', handleThemeChange);
      } else {
        mediaQuery.removeListener(handleThemeChange);
      }
      window.removeEventListener('standnote_backend_status', handleBackendStatus);
    };
  }, [dispatch]);

  return (
    <div className="min-h-screen flex flex-col bg-[#F7FAFF] dark:bg-[#0B101E] text-[#171B2B] dark:text-[#F8FAFC] transition-colors selection:bg-[#60B1FF]/30 selection:text-[#171B2B] relative overflow-x-hidden">
      {/* Subtle Ambient Background Lighting for Authenticated App */}
      <div
        className="fixed top-0 right-1/4 w-[35vw] h-[35vw] max-w-[500px] max-h-[500px] rounded-full opacity-20 dark:opacity-10 blur-[120px] pointer-events-none"
        style={{
          background: 'radial-gradient(circle, #319AFF 0%, rgba(0, 132, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />

      <BackendConnectionBanner />
      <TopNav />

      <div className="flex-1 flex w-full relative z-10">
        <Sidebar />

        <main className="flex-1 min-w-0 pb-20 md:pb-8 overflow-y-auto">
          <Outlet />
        </main>
      </div>

      <UploadModal />
      <ExtensionInstallModal
        isOpen={isExtensionModalOpen}
        onClose={() => setIsExtensionModalOpen(false)}
      />

      {/* Mobile Bottom Navigation Bar in Liquid Glass */}
      <nav
        aria-label="Mobile Workspace Navigation"
        className="md:hidden fixed bottom-0 left-0 right-0 h-16 glass-elevated border-t border-black/5 dark:border-white/10 flex items-center justify-between sm:justify-around gap-1 z-30 px-2 shadow-2xl overflow-x-auto"
      >
        <NavLink
          to="/app"
          end
          className={({ isActive }) =>
            `min-h-[44px] min-w-[48px] flex flex-col items-center justify-center gap-1 text-[10px] font-medium transition-colors shrink-0 px-2 rounded-lg ${
              isActive ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold' : 'text-[#667085] dark:text-[#94A3B8]'
            }`
          }
        >
          <LayoutDashboard className="w-4 h-4" />
          <span>Home</span>
        </NavLink>
        <NavLink
          to="/app/meetings"
          className={({ isActive }) =>
            `flex flex-col items-center gap-1 text-[10px] font-medium transition-colors shrink-0 px-2 ${
              isActive ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold' : 'text-[#667085] dark:text-[#94A3B8]'
            }`
          }
        >
          <CalendarDays className="w-4 h-4" />
          <span>Meetings</span>
        </NavLink>
        <NavLink
          to="/app/action-items"
          className={({ isActive }) =>
            `flex flex-col items-center gap-1 text-[10px] font-medium transition-colors shrink-0 px-2 ${
              isActive ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold' : 'text-[#667085] dark:text-[#94A3B8]'
            }`
          }
        >
          <CheckSquare className="w-4 h-4" />
          <span>Tasks</span>
        </NavLink>
        <NavLink
          to="/app/insights"
          className={({ isActive }) =>
            `flex flex-col items-center gap-1 text-[10px] font-medium transition-colors shrink-0 px-2 ${
              isActive ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold' : 'text-[#667085] dark:text-[#94A3B8]'
            }`
          }
        >
          <Sparkles className="w-4 h-4" />
          <span>Insights</span>
        </NavLink>
        <NavLink
          to="/app/management"
          className={({ isActive }) =>
            `flex flex-col items-center gap-1 text-[10px] font-medium transition-colors shrink-0 px-2 ${
              isActive ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold' : 'text-[#667085] dark:text-[#94A3B8]'
            }`
          }
        >
          <ShieldAlert className="w-4 h-4" />
          <span>Ops</span>
        </NavLink>
        <NavLink
          to="/app/organization"
          className={({ isActive }) =>
            `flex flex-col items-center gap-1 text-[10px] font-medium transition-colors shrink-0 px-2 ${
              isActive ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold' : 'text-[#667085] dark:text-[#94A3B8]'
            }`
          }
        >
          <Building2 className="w-4 h-4" />
          <span>Org</span>
        </NavLink>
        <NavLink
          to="/app/settings"
          className={({ isActive }) =>
            `flex flex-col items-center gap-1 text-[10px] font-medium transition-colors shrink-0 px-2 ${
              isActive ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold' : 'text-[#667085] dark:text-[#94A3B8]'
            }`
          }
        >
          <Settings className="w-4 h-4" />
          <span>Settings</span>
        </NavLink>
      </nav>
    </div>
  );
};
