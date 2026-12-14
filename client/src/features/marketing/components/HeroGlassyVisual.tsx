import React, { useState, useRef, useEffect } from 'react';
import { Mic, Activity, Sparkles, Radio } from 'lucide-react';

export const HeroGlassyVisual: React.FC = () => {
  const containerRef = useRef<HTMLDivElement>(null);
  const videoRef = useRef<HTMLVideoElement>(null);
  const [videoError, setVideoError] = useState(false);
  const [videoLoaded, setVideoLoaded] = useState(false);
  const [prefersReducedMotion, setPrefersReducedMotion] = useState(false);
  const [isVisible, setIsVisible] = useState(true);

  useEffect(() => {
    const mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    const syncPreference = () => setPrefersReducedMotion(mediaQuery.matches);
    syncPreference();
    mediaQuery.addEventListener('change', syncPreference);
    return () => mediaQuery.removeEventListener('change', syncPreference);
  }, []);

  useEffect(() => {
    const container = containerRef.current;
    if (!container || typeof IntersectionObserver === 'undefined') return;

    const observer = new IntersectionObserver(
      (entries) => {
        const entry = entries[0];
        if (entry) {
          setIsVisible(entry.isIntersecting);
        }
      },
      { threshold: 0.1 }
    );

    observer.observe(container);
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    const video = videoRef.current;
    if (!video || videoError) return;

    if (prefersReducedMotion || !isVisible) {
      video.pause();
      return;
    }

    video.playbackRate = 0.9;
    video.play().catch(() => {
      // Autoplay may be deferred until user interaction on some mobile browsers
    });
  }, [prefersReducedMotion, isVisible, videoError]);

  const showStaticFallback = videoError || prefersReducedMotion;

  return (
    <div
      ref={containerRef}
      className="relative w-full max-w-[280px] sm:max-w-[440px] lg:max-w-[580px] xl:max-w-[640px] aspect-square mx-auto flex items-center justify-center select-none touch-pan-y overflow-hidden sm:overflow-visible"
    >
      {/* Ambient Electric Blue Radial Glow Behind Visual */}
      <div
        className="absolute inset-4 rounded-full pointer-events-none opacity-45 dark:opacity-30 blur-3xl transition-opacity"
        style={{
          background: 'radial-gradient(circle at center, #319AFF 0%, #60B1FF 35%, rgba(0, 132, 255, 0) 70%)',
        }}
        aria-hidden="true"
      />

      {/* Acoustic Frequency Wave Rings (StandNote Meeting Intelligence) */}
      <div
        className="absolute inset-2 sm:inset-6 rounded-full border border-[#319AFF]/20 dark:border-[#60B1FF]/25 animate-acoustic-ring pointer-events-none"
        style={{ animationDelay: '0s' }}
        aria-hidden="true"
      />
      <div
        className="absolute inset-10 sm:inset-16 rounded-full border border-[#0084FF]/25 dark:border-[#319AFF]/25 animate-acoustic-ring pointer-events-none"
        style={{ animationDelay: '-2s' }}
        aria-hidden="true"
      />
      <div
        className="absolute inset-18 sm:inset-26 rounded-full border border-[#60B1FF]/30 dark:border-[#60B1FF]/20 animate-acoustic-ring pointer-events-none"
        style={{ animationDelay: '-4s' }}
        aria-hidden="true"
      />

      {/* Main 3D Glassy Orb Video */}
      {!showStaticFallback ? (
        <div className="relative w-full h-full flex items-center justify-center overflow-hidden sm:overflow-visible">
          <video
            ref={videoRef}
            autoPlay
            loop
            muted
            playsInline
            preload="metadata"
            onLoadedData={() => setVideoLoaded(true)}
            onError={() => setVideoError(true)}
            className="w-[106%] h-[106%] sm:w-[118%] sm:h-[118%] lg:w-[122%] lg:h-[122%] max-w-none object-contain pointer-events-none orb-electric-filter mix-blend-screen transition-opacity duration-700"
            style={{
              opacity: videoLoaded ? 1 : 0,
            }}
          >
            <source src="/assets/orb-purple.webm" type="video/webm" />
            <source src="https://future.co/images/homepage/glassy-orb/orb-purple.webm" type="video/webm" />
          </video>
        </div>
      ) : (
        /* Fallback: Luminous Generative Audio Orb */
        <div className="relative w-72 h-72 sm:w-96 sm:h-96 rounded-full flex items-center justify-center">
          <div
            className="w-full h-full rounded-full opacity-90 blur-xl animate-pulse"
            style={{
              background: 'radial-gradient(circle at 35% 35%, #60B1FF 0%, #319AFF 45%, #0084FF 70%, transparent 100%)',
            }}
          />
          <div className="absolute inset-6 rounded-full border border-white/40 shadow-inner" />
        </div>
      )}

      {/* StandNote Soundwave Signals Overlaying Perimeter */}
      <div className="hidden sm:flex absolute bottom-1 sm:-bottom-2 left-2 sm:left-10 glass-surface px-3.5 sm:px-4 py-2 sm:py-2.5 items-center gap-3 text-xs z-10 shadow-lg">
        <div className="w-7 h-7 rounded-lg bg-[#0084FF]/15 text-[#0084FF] dark:text-[#60B1FF] flex items-center justify-center shrink-0">
          <Mic className="w-4 h-4" />
        </div>
        <div className="space-y-0.5">
          <div className="flex items-center gap-2">
            <span className="font-semibold text-[#171B2B] dark:text-[#F8FAFC]">Multi-Speaker Diarization</span>
            <span className="w-2 h-2 rounded-full bg-[#0084FF] animate-ping" />
          </div>
          <div className="text-[11px] text-[#667085] dark:text-[#94A3B8] font-mono">
            44.1kHz Acoustic Capture
          </div>
        </div>
      </div>

      <div className="hidden sm:flex absolute top-1 sm:-top-3 right-2 sm:right-10 glass-surface px-3 sm:px-3.5 py-2 items-center gap-2.5 text-xs z-10 shadow-lg">
        <Activity className="w-3.5 h-3.5 text-[#0084FF] dark:text-[#60B1FF]" />
        <span className="text-[11px] font-semibold text-[#171B2B] dark:text-[#F8FAFC]">
          Live Meeting Synthesis
        </span>
      </div>
    </div>
  );
};
