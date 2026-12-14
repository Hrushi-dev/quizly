import React from 'react';
import { Loader2 } from 'lucide-react';

export type ButtonVariant =
  | 'primary'
  | 'luxury'
  | 'secondary'
  | 'outline'
  | 'ghost'
  | 'danger';

export type ButtonSize = 'sm' | 'md' | 'lg' | 'icon';

export interface ButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  loading?: boolean;
  fullWidth?: boolean;
  pill?: boolean;
}

const VARIANT_CLASSES: Record<ButtonVariant, string> = {
  primary: 'qz-btn-primary',
  luxury: 'qz-btn-primary',
  secondary: 'qz-btn-secondary',
  outline:
    'bg-transparent border border-[var(--qz-border-strong)] text-[var(--qz-text)] hover:border-[var(--qz-accent)] hover:bg-[var(--qz-accent-soft)] active:scale-[0.98] transition-all duration-150',
  ghost:
    'bg-transparent qz-text-secondary hover:qz-text hover:bg-[var(--qz-accent-soft)] active:scale-[0.98] transition-all duration-150',
  danger:
    'bg-[var(--qz-danger-soft)] border border-[var(--qz-danger)]/30 text-[var(--qz-danger)] hover:bg-[var(--qz-danger)] hover:text-white active:scale-[0.98] transition-all duration-150',
};

const SIZE_CLASSES: Record<ButtonSize, string> = {
  sm: 'min-h-[36px] px-3.5 py-1.5 text-xs gap-1.5',
  md: 'min-h-[44px] px-4.5 py-2 text-sm gap-2',
  lg: 'min-h-[52px] px-6 py-3 text-base gap-2.5',
  icon: 'min-h-[40px] min-w-[40px] p-2',
};

export const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(
  (
    {
      variant = 'primary',
      size = 'md',
      loading = false,
      fullWidth = false,
      pill = true,
      disabled,
      className = '',
      type = 'button',
      children,
      ...rest
    },
    ref
  ) => {
    const isDisabled = disabled || loading;
    const radiusClass =
      size === 'icon' ? 'rounded-full' : pill ? 'rounded-full' : 'rounded-2xl';
    return (
      <button
        ref={ref}
        type={type}
        disabled={isDisabled}
        className={`inline-flex items-center justify-center font-medium whitespace-nowrap select-none cursor-pointer disabled:opacity-45 disabled:cursor-not-allowed ${radiusClass} ${
          VARIANT_CLASSES[variant]
        } ${SIZE_CLASSES[size]} ${fullWidth ? 'w-full' : ''} ${className}`}
        {...rest}
      >
        {loading && <Loader2 className="h-4 w-4 animate-spin shrink-0" />}
        {children}
      </button>
    );
  }
);

Button.displayName = 'Button';
