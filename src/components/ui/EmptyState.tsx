import React from 'react';
import { ArrowRight } from 'lucide-react';
import { Button } from './Button';

type EmptyIllustrationKind = 'quizzes' | 'analytics' | 'history' | 'search';

interface EmptyStateProps {
  illustration: EmptyIllustrationKind;
  title: string;
  description: string;
  actionLabel?: string;
  onAction?: () => void;
}

const EmptyIllustration: React.FC<{ kind: EmptyIllustrationKind }> = ({ kind }) => {
  if (kind === 'quizzes') {
    return (
      <svg width="88" height="68" viewBox="0 0 88 68" fill="none" aria-hidden="true">
        <rect
          x="10"
          y="14"
          width="48"
          height="42"
          rx="8"
          fill="var(--qz-bg-secondary)"
          stroke="var(--qz-border-strong)"
          strokeWidth="1.25"
        />
        <rect
          x="24"
          y="8"
          width="52"
          height="46"
          rx="8"
          fill="var(--qz-surface)"
          stroke="var(--qz-border-strong)"
          strokeWidth="1.25"
        />
        <rect x="34" y="20" width="20" height="3.5" rx="1.75" fill="var(--qz-accent)" />
        <rect x="34" y="29" width="32" height="3" rx="1.5" fill="var(--qz-track)" />
        <rect x="34" y="36" width="24" height="3" rx="1.5" fill="var(--qz-track)" />
        <circle cx="68" cy="48" r="11" fill="var(--qz-cta-bg)" />
        <path
          d="M68 43.5V52.5M63.5 48H72.5"
          stroke="var(--qz-cta-text)"
          strokeWidth="1.8"
          strokeLinecap="round"
        />
      </svg>
    );
  }

  if (kind === 'analytics') {
    return (
      <svg width="88" height="68" viewBox="0 0 88 68" fill="none" aria-hidden="true">
        <rect
          x="12"
          y="10"
          width="64"
          height="48"
          rx="10"
          fill="var(--qz-bg-secondary)"
          stroke="var(--qz-border-strong)"
          strokeWidth="1.25"
        />
        <rect x="24" y="36" width="8" height="14" rx="2.5" fill="var(--qz-track)" />
        <rect x="38" y="28" width="8" height="22" rx="2.5" fill="var(--qz-track)" />
        <rect x="52" y="20" width="8" height="30" rx="2.5" fill="var(--qz-accent)" />
      </svg>
    );
  }

  if (kind === 'history') {
    return (
      <svg width="88" height="68" viewBox="0 0 88 68" fill="none" aria-hidden="true">
        <circle
          cx="44"
          cy="34"
          r="22"
          fill="var(--qz-bg-secondary)"
          stroke="var(--qz-border-strong)"
          strokeWidth="1.25"
        />
        <circle
          cx="44"
          cy="34"
          r="15"
          stroke="var(--qz-accent)"
          strokeWidth="2"
          strokeDasharray="68 28"
          strokeLinecap="round"
        />
        <path
          d="M44 25V35L50 38"
          stroke="var(--qz-text)"
          strokeWidth="1.8"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
    );
  }

  return (
    <svg width="88" height="68" viewBox="0 0 88 68" fill="none" aria-hidden="true">
      <circle
        cx="41"
        cy="32"
        r="16"
        fill="var(--qz-bg-secondary)"
        stroke="var(--qz-border-strong)"
        strokeWidth="1.4"
      />
      <circle cx="41" cy="32" r="8" stroke="var(--qz-accent)" strokeWidth="1.8" />
      <path
        d="M53 44L63 54"
        stroke="var(--qz-text)"
        strokeOpacity="0.65"
        strokeWidth="2.4"
        strokeLinecap="round"
      />
    </svg>
  );
};

export const EmptyState: React.FC<EmptyStateProps> = ({
  illustration,
  title,
  description,
  actionLabel,
  onAction,
}) => {
  return (
    <div className="rounded-xl qz-card px-6 py-11 text-center max-w-lg mx-auto">
      <div className="mx-auto flex justify-center">
        <EmptyIllustration kind={illustration} />
      </div>
      <h2 className="mt-4 font-display text-lg font-semibold qz-text">{title}</h2>
      <p className="mt-1.5 text-sm leading-relaxed qz-text-secondary max-w-md mx-auto">
        {description}
      </p>
      {actionLabel && onAction && (
        <div className="mt-5 flex justify-center">
          <Button variant="primary" size="md" onClick={onAction}>
            <span>{actionLabel}</span>
            <ArrowRight className="h-4 w-4" />
          </Button>
        </div>
      )}
    </div>
  );
};
