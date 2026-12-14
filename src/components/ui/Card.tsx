import React from 'react';

export interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  elevated?: boolean;
  interactive?: boolean;
}

export const Card: React.FC<CardProps> = ({
  elevated = false,
  interactive = false,
  className = '',
  children,
  ...rest
}) => (
  <div
    className={`rounded-xl qz-card transition-colors duration-150 ${
      elevated ? 'bg-[var(--qz-surface-elevated)]' : ''
    } ${
      interactive ? 'hover:border-[var(--qz-border-strong)]' : ''
    } ${className}`}
    {...rest}
  >
    {children}
  </div>
);

export const CardHeader: React.FC<React.HTMLAttributes<HTMLDivElement>> = ({
  className = '',
  children,
  ...rest
}) => (
  <div className={`px-5 pt-5 pb-3 ${className}`} {...rest}>
    {children}
  </div>
);

export const CardTitle: React.FC<React.HTMLAttributes<HTMLHeadingElement>> = ({
  className = '',
  children,
  ...rest
}) => (
  <h3
    className={`font-display text-base font-semibold tracking-tight qz-text ${className}`}
    {...rest}
  >
    {children}
  </h3>
);

export const CardDescription: React.FC<
  React.HTMLAttributes<HTMLParagraphElement>
> = ({ className = '', children, ...rest }) => (
  <p className={`text-sm qz-text-secondary leading-relaxed ${className}`} {...rest}>
    {children}
  </p>
);

export const CardContent: React.FC<React.HTMLAttributes<HTMLDivElement>> = ({
  className = '',
  children,
  ...rest
}) => (
  <div className={`px-5 pb-5 ${className}`} {...rest}>
    {children}
  </div>
);
