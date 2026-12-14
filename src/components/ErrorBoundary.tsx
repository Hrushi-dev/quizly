import React from 'react';
import { AlertTriangle, RotateCcw } from 'lucide-react';
import { Button } from './ui/Button';

interface ErrorBoundaryState {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends React.Component<
  { children: React.ReactNode },
  ErrorBoundaryState
> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    let readable = error.message || 'An unexpected error occurred.';
    try {
      const parsed = JSON.parse(error.message) as {
        error?: string;
        operationType?: string;
        path?: string;
      };
      if (parsed && parsed.error) {
        readable = `${parsed.error}${parsed.path ? ` (${parsed.operationType} ${parsed.path})` : ''}`;
      }
    } catch {
      // Standard error string
    }
    return { hasError: true, message: readable };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo) {
    console.error('QUIZLY ErrorBoundary caught:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-dvh-ios flex items-center justify-center qz-canvas px-5 pt-safe pb-safe">
          <div className="w-full max-w-md rounded-xl qz-card p-6">
            <div className="flex items-center gap-3 text-[var(--qz-danger)]">
              <AlertTriangle className="h-5 w-5 shrink-0" />
              <h2 className="font-display text-lg font-semibold qz-text">
                Something went wrong
              </h2>
            </div>
            <p className="mt-3 text-sm leading-relaxed qz-text-secondary">
              {this.state.message}
            </p>
            <Button
              variant="primary"
              size="md"
              fullWidth
              onClick={() => window.location.reload()}
              className="mt-5"
            >
              <RotateCcw className="h-4 w-4" />
              <span>Reload QUIZLY</span>
            </Button>
          </div>
        </div>
      );
    }

    return this.props.children;
  }
}
