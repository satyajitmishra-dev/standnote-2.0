import React, { useEffect, useRef, useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import { setThemeMode, ThemeMode } from '../../features/settings/settingsSlice';
import {
  Sun,
  Moon,
  Laptop,
  ArrowRight,
  Menu,
  X,
  Radio,
  ShieldCheck,
} from 'lucide-react';

export const PublicLayout: React.FC = () => {
  const dispatch = useAppDispatch();
  const { themeMode } = useAppSelector((state) => state.settings);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const mobileMenuButtonRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!mobileMenuOpen) return;

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setMobileMenuOpen(false);
        mobileMenuButtonRef.current?.focus();
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [mobileMenuOpen]);

  const cycleTheme = () => {
    const modes: ThemeMode[] = ['system', 'light', 'dark'];
    const currentIndex = modes.indexOf(themeMode);
    const nextMode = modes[(currentIndex + 1) % modes.length];
    dispatch(setThemeMode(nextMode));
  };

  return (
    <div className="min-h-screen flex flex-col bg-white dark:bg-[#0B101E] text-[#171B2B] dark:text-[#F8FAFC] transition-colors selection:bg-[#60B1FF]/30 selection:text-[#171B2B] relative overflow-x-hidden">
      {/* Ambient Lighting Layer: Layered Blurred Gradient Ellipses */}
      <div
        className="fixed -top-24 -left-24 w-[42vw] h-[42vw] max-w-[600px] max-h-[600px] rounded-full pointer-events-none opacity-40 dark:opacity-20 blur-[100px] transition-opacity"
        style={{
          background: 'radial-gradient(circle, #60B1FF 0%, rgba(96, 177, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />
      <div
        className="fixed top-12 right-0 w-[45vw] h-[45vw] max-w-[650px] max-h-[650px] rounded-full pointer-events-none opacity-35 dark:opacity-25 blur-[120px] transition-opacity"
        style={{
          background: 'radial-gradient(circle, #319AFF 0%, rgba(0, 132, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />
      <div
        className="fixed bottom-0 left-1/3 w-[50vw] h-[50vw] max-w-[700px] max-h-[700px] rounded-full pointer-events-none opacity-20 dark:opacity-10 blur-[130px] transition-opacity"
        style={{
          background: 'radial-gradient(circle, #60B1FF 0%, rgba(96, 177, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />

      {/* Floating Sticky Liquid Glass Top Navigation */}
      <div className="sticky top-3 sm:top-6 z-40 w-full px-3 sm:px-6 pointer-events-none">
        <header className="max-w-5xl mx-auto h-16 rounded-2xl glass-elevated px-3 sm:px-6 flex items-center justify-between gap-2 sm:gap-4 pointer-events-auto shadow-lg border border-black/5 dark:border-white/10">
          {/* Brand Wordmark */}
          <NavLink
            to="/"
            className="flex items-center gap-2.5 text-lg font-bold tracking-tight text-[#171B2B] dark:text-[#F8FAFC] whitespace-nowrap shrink-0 group"
          >
            <div className="w-8 h-8 rounded-xl bg-gradient-to-br from-[#0084FF] to-[#319AFF] flex items-center justify-center text-white shadow-md group-hover:scale-105 transition-transform">
              <Radio className="w-4 h-4 stroke-[2.5]" />
            </div>
            <span className="font-brand text-2xl tracking-tight text-[#171B2B] dark:text-[#F8FAFC]">StandNote</span>
            <span className="text-[10px] font-mono font-bold text-[#0084FF] dark:text-[#60B1FF] px-1.5 py-0.5 rounded-full bg-[#0084FF]/10 dark:bg-white/10 border border-[#0084FF]/20">
              2.0
            </span>
          </NavLink>

          {/* Navigation Links (Desktop) */}
          <nav className="hidden md:flex items-center gap-7 text-xs sm:text-sm font-medium">
            <NavLink
              to="/"
              end
              className={({ isActive }) =>
                `whitespace-nowrap transition-colors ${
                  isActive
                    ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold'
                    : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
                }`
              }
            >
              Product
            </NavLink>
            <NavLink
              to="/features"
              className={({ isActive }) =>
                `whitespace-nowrap transition-colors ${
                  isActive
                    ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold'
                    : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
                }`
              }
            >
              Features
            </NavLink>
            <NavLink
              to="/how-it-works"
              className={({ isActive }) =>
                `whitespace-nowrap transition-colors ${
                  isActive
                    ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold'
                    : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
                }`
              }
            >
              How It Works
            </NavLink>
            <NavLink
              to="/pricing"
              className={({ isActive }) =>
                `whitespace-nowrap transition-colors ${
                  isActive
                    ? 'text-[#0084FF] dark:text-[#60B1FF] font-semibold'
                    : 'text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC]'
                }`
              }
            >
              Pricing
            </NavLink>
          </nav>

          {/* Right Action Cluster: Theme Switcher + Auth CTAs */}
          <div className="flex items-center gap-1.5 sm:gap-2.5 shrink-0">
            {/* 3-Mode Theme Selector */}
            <button
              type="button"
              onClick={cycleTheme}
              title={`Theme: ${themeMode.toUpperCase()} (Click to cycle Light / Dark / System)`}
              aria-label={`Cycle theme mode (current: ${themeMode})`}
              className="min-h-[44px] min-w-[44px] px-2.5 sm:px-3 py-2 rounded-xl text-[#667085] dark:text-[#94A3B8] glass-surface hover:text-[#171B2B] dark:hover:text-[#F8FAFC] transition-colors flex items-center justify-center gap-1.5 text-xs font-mono"
            >
              {themeMode === 'system' ? (
                <>
                  <Laptop className="w-4 h-4 text-[#0084FF] dark:text-[#60B1FF]" />
                  <span className="hidden sm:inline">Auto</span>
                </>
              ) : themeMode === 'dark' ? (
                <>
                  <Moon className="w-4 h-4 text-[#60B1FF]" />
                  <span className="hidden sm:inline">Dark</span>
                </>
              ) : (
                <>
                  <Sun className="w-4 h-4 text-[#0084FF]" />
                  <span className="hidden sm:inline">Light</span>
                </>
              )}
            </button>

            <NavLink
              to="/login"
              className="hidden md:inline-flex items-center min-h-[44px] text-xs font-semibold text-[#667085] dark:text-[#94A3B8] hover:text-[#171B2B] dark:hover:text-[#F8FAFC] px-3 py-2 transition-colors whitespace-nowrap"
            >
              Sign In
            </NavLink>

            {/* Electric Blue Glass CTA with Circular Arrow */}
            <NavLink
              to="/register"
              className="hidden sm:inline-flex glass-btn-primary items-center gap-2 px-4 py-2 min-h-[44px] text-xs whitespace-nowrap"
            >
              <span>Get Started</span>
              <div className="w-4 h-4 rounded-full bg-white/20 flex items-center justify-center">
                <ArrowRight className="w-2.5 h-2.5 stroke-[2.5]" />
              </div>
            </NavLink>

            {/* Mobile Menu Toggle */}
            <button
              ref={mobileMenuButtonRef}
              type="button"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
              aria-expanded={mobileMenuOpen}
              aria-controls="public-mobile-drawer"
              aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
              className="md:hidden min-h-[44px] min-w-[44px] flex items-center justify-center p-2 text-[#667085] dark:text-[#94A3B8] glass-surface rounded-xl"
            >
              {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
            </button>
          </div>
        </header>

        {/* Mobile Slide-out Liquid Glass Drawer */}
        {mobileMenuOpen && (
          <div
            id="public-mobile-drawer"
            role="dialog"
            aria-label="Mobile Navigation"
            className="md:hidden max-w-5xl mx-auto mt-2 glass-elevated px-4 py-4 space-y-3 pointer-events-auto shadow-2xl border border-black/5 dark:border-white/10 animate-in slide-in-from-top-2 duration-150"
          >
            <nav className="flex flex-col gap-2 text-sm font-medium" aria-label="Primary Mobile Navigation">
              <NavLink
                to="/"
                onClick={() => setMobileMenuOpen(false)}
                className="min-h-[44px] flex items-center px-3.5 py-2.5 rounded-xl glass-surface text-[#171B2B] dark:text-[#F8FAFC]"
              >
                Product
              </NavLink>
              <NavLink
                to="/features"
                onClick={() => setMobileMenuOpen(false)}
                className="min-h-[44px] flex items-center px-3.5 py-2.5 rounded-xl glass-surface text-[#171B2B] dark:text-[#F8FAFC]"
              >
                Features
              </NavLink>
              <NavLink
                to="/how-it-works"
                onClick={() => setMobileMenuOpen(false)}
                className="min-h-[44px] flex items-center px-3.5 py-2.5 rounded-xl glass-surface text-[#171B2B] dark:text-[#F8FAFC]"
              >
                How It Works
              </NavLink>
              <NavLink
                to="/pricing"
                onClick={() => setMobileMenuOpen(false)}
                className="min-h-[44px] flex items-center px-3.5 py-2.5 rounded-xl glass-surface text-[#171B2B] dark:text-[#F8FAFC]"
              >
                Pricing
              </NavLink>
              <div className="border-t border-black/5 dark:border-white/10 pt-3 grid grid-cols-1 min-[360px]:grid-cols-2 gap-2.5">
                <NavLink
                  to="/login"
                  onClick={() => setMobileMenuOpen(false)}
                  className="min-h-[44px] flex items-center justify-center px-3 py-2.5 rounded-xl glass-surface text-xs font-semibold text-[#0084FF] dark:text-[#60B1FF]"
                >
                  Sign In
                </NavLink>
                <NavLink
                  to="/register"
                  onClick={() => setMobileMenuOpen(false)}
                  className="min-h-[44px] glass-btn-primary flex items-center justify-center gap-2 px-4 py-2.5 text-xs font-semibold"
                >
                  <span>Get Started</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </NavLink>
              </div>
            </nav>
          </div>
        )}
      </div>

      {/* Main Page Outlet */}
      <main className="flex-1 relative z-10">
        <Outlet />
      </main>

      {/* Minimal Liquid Glass Footer */}
      <footer className="relative z-10 border-t border-black/5 dark:border-white/10 bg-white/40 dark:bg-[#0B101E]/50 backdrop-blur-md py-12 px-4 sm:px-6 lg:px-8 mt-20 transition-colors">
        <div className="max-w-7xl mx-auto grid grid-cols-2 md:grid-cols-4 gap-8 mb-12">
          {/* Brand Column */}
          <div className="col-span-2 md:col-span-1 space-y-3">
            <div className="flex items-center gap-2">
              <div className="w-6 h-6 rounded-lg bg-[#0084FF] flex items-center justify-center text-white">
                <Radio className="w-3.5 h-3.5 stroke-[2.5]" />
              </div>
              <span className="font-brand text-xl font-bold text-[#171B2B] dark:text-[#F8FAFC]">StandNote</span>
            </div>
            <p className="text-xs text-[#667085] dark:text-[#94A3B8] leading-relaxed">
              Every meeting deserves a second brain. Automated multi-speaker diarization, executive briefs, and accountable team deliverables.
            </p>
          </div>

          {/* Product Links */}
          <div className="space-y-2.5">
            <div className="text-xs font-semibold uppercase tracking-wider text-[#171B2B] dark:text-[#F8FAFC]">
              Product
            </div>
            <ul className="space-y-1.5 text-xs text-[#667085] dark:text-[#94A3B8]">
              <li><NavLink to="/features" className="hover:text-[#0084FF] dark:hover:text-[#60B1FF]">Features</NavLink></li>
              <li><NavLink to="/how-it-works" className="hover:text-[#0084FF] dark:hover:text-[#60B1FF]">How It Works</NavLink></li>
              <li><NavLink to="/pricing" className="hover:text-[#0084FF] dark:hover:text-[#60B1FF]">Pricing</NavLink></li>
              <li><NavLink to="/app" className="hover:text-[#0084FF] dark:hover:text-[#60B1FF]">Live Workspace</NavLink></li>
            </ul>
          </div>

          {/* Architecture & Security */}
          <div className="space-y-2.5">
            <div className="text-xs font-semibold uppercase tracking-wider text-[#171B2B] dark:text-[#F8FAFC]">
              Security & Trust
            </div>
            <ul className="space-y-1.5 text-xs text-[#667085] dark:text-[#94A3B8]">
              <li><span>AES-256 Cloud Encryption</span></li>
              <li><span>Zero Model Training Retention</span></li>
              <li><span>Server-Authoritative RBAC</span></li>
              <li><span>SOC-2 Type II Ready</span></li>
            </ul>
          </div>

          {/* Legal & Governance */}
          <div className="space-y-2.5">
            <div className="text-xs font-semibold uppercase tracking-wider text-[#171B2B] dark:text-[#F8FAFC]">
              Legal & Compliance
            </div>
            <ul className="space-y-1.5 text-xs text-[#667085] dark:text-[#94A3B8]">
              <li><NavLink to="/privacy" className="hover:text-[#0084FF] dark:hover:text-[#60B1FF]">Privacy Policy</NavLink></li>
              <li><NavLink to="/terms" className="hover:text-[#0084FF] dark:hover:text-[#60B1FF]">Terms of Service</NavLink></li>
              <li><NavLink to="/security" className="hover:text-[#0084FF] dark:hover:text-[#60B1FF]">Security Trust Center</NavLink></li>
            </ul>
          </div>
        </div>

        <div className="max-w-7xl mx-auto pt-6 border-t border-black/5 dark:border-white/10 flex flex-col sm:flex-row items-center justify-between text-xs text-[#667085] dark:text-[#94A3B8] gap-3">
          <div>
            © {new Date().getFullYear()} StandNote 2.0. All rights reserved.
          </div>
          <div className="flex items-center gap-2">
            <span>Built for clearer conversations and more accountable work</span>
          </div>
        </div>
      </footer>
    </div>
  );
};
