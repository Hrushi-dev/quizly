import React, { useCallback, useState } from 'react';
import { CheckCircle2, Loader2 } from 'lucide-react';
import { AuthScreen } from './components/auth/AuthScreen';
import { ErrorBoundary } from './components/ErrorBoundary';
import { OfflineIndicator } from './components/PWAControls';
import { StudentDashboard } from './components/student/StudentDashboard';
import { TeacherDashboard } from './components/teacher/TeacherDashboard';
import { AuthProvider, useAuth } from './contexts/AuthContext';
import { useTheme } from './hooks/useTheme';

const QuizlyAppInner: React.FC = () => {
  const { authReady, firebaseUser, profile } = useAuth();
  const { preference, isDark, setPreference, toggleTheme } = useTheme();
  const [toast, setToast] = useState<string | null>(null);

  const notify = useCallback((message: string) => {
    setToast(message);
    window.setTimeout(() => {
      setToast((current) => (current === message ? null : current));
    }, 3200);
  }, []);

  if (!authReady) {
    return (
      <div className="min-h-dvh-ios flex flex-col items-center justify-center qz-canvas qz-text pt-safe pb-safe px-5">
        <div className="h-12 w-12 rounded-xl border qz-border bg-[#111113] p-1 flex items-center justify-center overflow-hidden">
          <img
            src="/logo-mark.png"
            alt="QUIZLY"
            className="h-full w-full rounded-lg object-cover"
          />
        </div>
        <p className="mt-4 font-display text-base font-bold tracking-tight qz-text">
          QUIZLY
        </p>
        <div className="mt-2 flex items-center gap-2 text-xs font-medium qz-text-secondary">
          <Loader2 className="h-3.5 w-3.5 animate-spin qz-accent-text" />
          <span>Loading workspace...</span>
        </div>
      </div>
    );
  }

  return (
    <>
      <OfflineIndicator />

      {!firebaseUser || !profile ? (
        <AuthScreen isDark={isDark} onToggleTheme={toggleTheme} />
      ) : profile.role === 'teacher' ? (
        <TeacherDashboard
          profile={profile}
          isDark={isDark}
          themePreference={preference}
          onChangeTheme={setPreference}
          onToggleTheme={toggleTheme}
          onNotify={notify}
        />
      ) : (
        <StudentDashboard
          profile={profile}
          isDark={isDark}
          themePreference={preference}
          onChangeTheme={setPreference}
          onToggleTheme={toggleTheme}
          onNotify={notify}
        />
      )}

      {toast && (
        <div
          role="status"
          aria-live="polite"
          className="fixed bottom-24 lg:bottom-6 left-1/2 -translate-x-1/2 z-50 mb-safe max-w-[90vw] rounded-lg bg-[var(--qz-surface-elevated)] border border-[var(--qz-border-strong)] qz-text px-4 py-2.5 text-sm font-medium shadow-[var(--qz-shadow-float)] inline-flex items-center gap-2 text-center"
        >
          <CheckCircle2 className="h-4 w-4 text-[var(--qz-success)] shrink-0" />
          <span>{toast}</span>
        </div>
      )}
    </>
  );
};

export default function App() {
  return (
    <ErrorBoundary>
      <AuthProvider>
        <QuizlyAppInner />
      </AuthProvider>
    </ErrorBoundary>
  );
}
