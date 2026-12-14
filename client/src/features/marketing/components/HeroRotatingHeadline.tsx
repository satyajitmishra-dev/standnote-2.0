import React, { useState, useEffect, useRef } from 'react';

const PHRASES = [
  'Turn conversations into clear actions.',
  'Capture every important detail.',
  'Never lose track of a decision.',
  'Spend less time taking notes.',
  'Make every meeting count.',
];

const TYPING_SPEED = 40; // ms per char
const DELETING_SPEED = 22; // ms per char
const PAUSE_DURATION = 2500; // ms to pause after typing full phrase

export const HeroRotatingHeadline: React.FC = () => {
  const [phraseIndex, setPhraseIndex] = useState(0);
  const [displayText, setDisplayText] = useState('');
  const [isDeleting, setIsDeleting] = useState(false);
  const [prefersReducedMotion, setPrefersReducedMotion] = useState(false);
  const timerRef = useRef<number | null>(null);

  // Check user motion preferences on mount
  useEffect(() => {
    const mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    setPrefersReducedMotion(mediaQuery.matches);

    const handler = (event: MediaQueryListEvent) => {
      setPrefersReducedMotion(event.matches);
    };

    if (mediaQuery.addEventListener) {
      mediaQuery.addEventListener('change', handler);
      return () => mediaQuery.removeEventListener('change', handler);
    }
  }, []);

  // Typing / deleting loop
  useEffect(() => {
    if (prefersReducedMotion) {
      setDisplayText(PHRASES[0]);
      return;
    }

    const currentPhrase = PHRASES[phraseIndex];

    if (!isDeleting && displayText === currentPhrase) {
      // Pause at full text
      timerRef.current = window.setTimeout(() => {
        setIsDeleting(true);
      }, PAUSE_DURATION);
      return () => {
        if (timerRef.current) clearTimeout(timerRef.current);
      };
    }

    if (isDeleting && displayText === '') {
      // Advance to next phrase
      setIsDeleting(false);
      setPhraseIndex((prev) => (prev + 1) % PHRASES.length);
      return;
    }

    const delay = isDeleting ? DELETING_SPEED : TYPING_SPEED;

    timerRef.current = window.setTimeout(() => {
      setDisplayText((prev) => {
        if (isDeleting) {
          return currentPhrase.substring(0, prev.length - 1);
        } else {
          return currentPhrase.substring(0, prev.length + 1);
        }
      });
    }, delay);

    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
    };
  }, [displayText, isDeleting, phraseIndex, prefersReducedMotion]);

  return (
    <div className="space-y-2">
      {/* Eyebrow Label */}
      <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full glass-surface text-[#0084FF] dark:text-[#60B1FF] text-[11px] font-bold tracking-widest uppercase border border-[#0084FF]/20 shadow-xs">
        <span className="w-1.5 h-1.5 rounded-full bg-[#0084FF] animate-pulse" />
        <span>Meetings, Made Meaningful</span>
      </div>

      {/* Anchor headline in Fustat */}
      <h1 className="font-heading text-4xl sm:text-6xl lg:text-[4.25rem] xl:text-[4.75rem] font-bold tracking-[-0.035em] text-[#171B2B] dark:text-[#F8FAFC] leading-[1.04]">
        Be present in every conversation.
      </h1>

      {/* Rotating typed phrase with fixed min-height to guarantee zero layout shifts */}
      <div className="min-h-[2.4em] sm:min-h-[2em] lg:min-h-[1.9em] flex items-start">
        <span
          className="font-heading text-2xl sm:text-3xl lg:text-4xl font-semibold tracking-[-0.02em] text-[#0084FF] dark:text-[#60B1FF] leading-snug"
          aria-live="polite"
        >
          {displayText}
          {!prefersReducedMotion && (
            <span
              className="inline-block w-[3px] h-[0.85em] ml-1.5 bg-[#0084FF] dark:bg-[#60B1FF] align-middle animate-pulse"
              aria-hidden="true"
            />
          )}
        </span>
      </div>
    </div>
  );
};
