import React from 'react';

export type BadgeTone = 'neutral' | 'accent' | 'success' | 'warning' | 'danger';

const TONE_CLASSES: Record<BadgeTone, string> = {
  neutral: 'bg-[var(--qz-surface-elevated)] qz-text-secondary border qz-border',
  accent:
    'bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] text-[var(--qz-accent)]',
  success:
    'bg-[var(--qz-success-soft)] border border-[var(--qz-success)]/25 text-[var(--qz-success)]',
  warning:
    'bg-[var(--qz-warning-soft)] border border-[var(--qz-warning)]/25 text-[var(--qz-warning)]',
  danger:
    'bg-[var(--qz-danger-soft)] border border-[var(--qz-danger)]/25 text-[var(--qz-danger)]',
};

export interface BadgeProps extends React.HTMLAttributes<HTMLSpanElement> {
  tone?: BadgeTone;
}

export const Badge: React.FC<BadgeProps> = ({
  tone = 'neutral',
  className = '',
  children,
  ...rest
}) => (
  <span
    className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-[11px] font-medium whitespace-nowrap ${TONE_CLASSES[tone]} ${className}`}
    {...rest}
  >
    {children}
  </span>
);
