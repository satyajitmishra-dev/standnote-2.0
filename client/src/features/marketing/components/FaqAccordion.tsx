import React, { useState } from 'react';
import { ChevronDown } from 'lucide-react';

interface FaqItem {
  id: string;
  question: string;
  answer: string;
}

const FAQS: FaqItem[] = [
  {
    id: 'formats',
    question: 'What audio and video formats does StandNote support?',
    answer:
      'StandNote accepts all standard recording formats including MP3, WAV, M4A, AAC, MP4, and WebM. You can upload local recordings directly from Zoom, Google Meet, Microsoft Teams, Slack huddles, or voice memos up to 4 hours per file.',
  },
  {
    id: 'diarization',
    question: 'How does multi-speaker identification work?',
    answer:
      'Our acoustic diarization engine analyzes vocal frequency signatures to distinguish different speakers throughout the conversation. Each speaker is assigned a unique lane with millisecond-accurate timestamps, enabling you to click any sentence to jump straight to that moment in the original audio.',
  },
  {
    id: 'summaries',
    question: 'How are executive briefs and action items generated?',
    answer:
      'Rather than outputting generic text, our intelligence pipeline synthesizes discussions into three distinct artifacts: an executive summary of key discussion points, concrete decisions agreed upon by the squad, and structured action items with assignees and target completion dates.',
  },
  {
    id: 'search',
    question: 'Can I search across all past team meetings in one place?',
    answer:
      'Yes. StandNote builds a full-text searchable intelligence index for your workspace. You can search by keyword, speaker name, decision topic, or date to retrieve the exact quote and audio timestamp across months of meetings.',
  },
  {
    id: 'security',
    question: 'How does StandNote protect our proprietary meeting data?',
    answer:
      'Your privacy is our foundational priority. We operate under a strict zero-retention policy for AI model training: your customer audio, transcripts, and notes are never used to train public or proprietary models. Data is encrypted in transit (TLS 1.3) and at rest (AES-256) with strict multi-tenant role isolation (Owner, Admin, Member).',
  },
  {
    id: 'pricing-inr',
    question: 'How does India-first billing work, and can I receive a GST invoice?',
    answer:
      'All plans are priced transparently in Indian Rupees (INR ₹) with no foreign transaction conversion fees. We support UPI, domestic credit/debit cards, and Netbanking. Automatic GST-compliant tax invoices with your company GSTIN are available directly in your billing settings.',
  },
];

export const FaqAccordion: React.FC = () => {
  const [openId, setOpenId] = useState<string | null>('formats');

  const toggle = (id: string) => {
    setOpenId(openId === id ? null : id);
  };

  return (
    <div className="space-y-3.5 max-w-3xl mx-auto">
      {FAQS.map((faq) => {
        const isOpen = openId === faq.id;
        return (
          <div
            key={faq.id}
            className={`transition-all rounded-2xl ${
              isOpen
                ? 'glass-elevated border-[#0084FF]/30 dark:border-[#60B1FF]/30 shadow-md'
                : 'glass-surface hover:border-[#0084FF]/20'
            }`}
          >
            <button
              onClick={() => toggle(faq.id)}
              className="w-full text-left p-4 sm:p-5 flex items-center justify-between gap-4 font-semibold text-sm sm:text-base text-[#171B2B] dark:text-[#F8FAFC] focus:outline-none"
              aria-expanded={isOpen}
              aria-controls={`faq-answer-${faq.id}`}
            >
              <span>{faq.question}</span>
              <ChevronDown
                className={`w-4 h-4 text-[#0084FF] dark:text-[#60B1FF] shrink-0 transition-transform duration-200 ${
                  isOpen ? 'rotate-180' : ''
                }`}
              />
            </button>
            {isOpen && (
              <div
                id={`faq-answer-${faq.id}`}
                className="px-4 pb-4 sm:px-5 sm:pb-5 text-xs sm:text-sm text-[#667085] dark:text-[#94A3B8] leading-relaxed animate-in fade-in-50 duration-150"
              >
                {faq.answer}
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
};
