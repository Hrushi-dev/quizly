import React, { useState } from 'react';
import { motion } from 'motion/react';
import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  CheckCircle2,
  GraduationCap,
  Moon,
  Play,
  Sun,
  UserCheck,
} from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import type { UserRole } from '../../types/quiz';
import { GuestDemo } from '../guest/GuestDemo';
import { Button } from '../ui/Button';
import {
  LandingWorkflowIllustration,
  StudentWorkflowIllustration,
  TeacherWorkflowIllustration,
} from '../ui/RoleIllustrations';

interface AuthScreenProps {
  isDark: boolean;
  onToggleTheme: () => void;
}

type LandingView = 'landing' | 'student' | 'teacher' | 'demo';

export const AuthScreen: React.FC<AuthScreenProps> = ({
  isDark,
  onToggleTheme,
}) => {
  const {
    firebaseUser,
    authBusy,
    authError,
    pendingJoinCode,
    intendedRole,
    signInWithGoogleForRole,
    completeOnboarding,
    signOutUser,
    clearAuthError,
  } = useAuth();

  const [view, setView] = useState<LandingView>(() =>
    pendingJoinCode ? 'student' : intendedRole || 'landing'
  );
  const [authMode, setAuthMode] = useState<'login' | 'signup'>('login');
  const [onboardingRole, setOnboardingRole] = useState<UserRole>(
    pendingJoinCode ? 'student' : intendedRole || 'teacher'
  );
  const [displayName, setDisplayName] = useState<string>(
    firebaseUser?.displayName || ''
  );

  // Guest Demo Mode (limited sample attempt, no auth or classroom data)
  if (view === 'demo' && !firebaseUser) {
    return (
      <GuestDemo
        isDark={isDark}
        onToggleTheme={onToggleTheme}
        onExit={() => setView('landing')}
        onRegisterRole={(role) => {
          clearAuthError();
          setAuthMode('signup');
          setView(role);
        }}
      />
    );
  }

  // First-time Google Sign-In Role & Name Confirmation
  if (firebaseUser) {
    const initialName =
      displayName ||
      firebaseUser.displayName ||
      firebaseUser.email?.split('@')[0] ||
      '';

    const handleFinish = async (e: React.FormEvent) => {
      e.preventDefault();
      await completeOnboarding(onboardingRole, initialName);
    };

    return (
      <div
        data-role={onboardingRole}
        className="min-h-dvh-ios flex flex-col qz-canvas pt-safe pb-safe"
      >
        <header className="w-full max-w-md mx-auto px-5 h-16 flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <img src="/logo-mark.png" alt="QUIZLY" className="h-7 w-7 rounded-lg object-cover" />
            <span className="text-xs font-semibold tracking-[0.22em] uppercase qz-text">
              QUIZLY
            </span>
          </div>
          <Button
            variant="secondary"
            size="icon"
            onClick={onToggleTheme}
            aria-label="Toggle theme"
          >
            {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
          </Button>
        </header>

        <main className="flex-1 flex items-center justify-center px-5 pb-10">
          <motion.form
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.18 }}
            onSubmit={handleFinish}
            className="w-full max-w-md rounded-3xl qz-card p-6 space-y-5"
          >
            <div className="text-center">
              <div className="mx-auto h-11 w-11 rounded-full bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] flex items-center justify-center qz-accent-text">
                <UserCheck className="h-5 w-5" />
              </div>
              <h1 className="mt-3 font-serif-editorial text-3xl font-semibold qz-text">
                Choose your role
              </h1>
              <p className="mt-1 text-xs qz-text-secondary truncate">
                {firebaseUser.email}
              </p>
            </div>

            {authError && (
              <div className="rounded-2xl bg-[var(--qz-danger-soft)] border border-[var(--qz-danger)]/25 px-4 py-2.5 text-xs text-[var(--qz-danger)] text-center">
                {authError}
              </div>
            )}

            <div className="grid grid-cols-2 gap-3">
              <button
                type="button"
                onClick={() => setOnboardingRole('student')}
                className={`min-h-[96px] rounded-2xl p-4 text-center border transition-all cursor-pointer flex flex-col items-center justify-center gap-2 ${
                  onboardingRole === 'student'
                    ? 'border-[var(--qz-accent)] bg-[var(--qz-accent-soft)]'
                    : 'qz-border qz-well'
                }`}
              >
                <BookOpen className="h-6 w-6 qz-accent-text" />
                <span className="text-sm font-semibold qz-text">Student</span>
              </button>

              <button
                type="button"
                onClick={() => setOnboardingRole('teacher')}
                className={`min-h-[96px] rounded-2xl p-4 text-center border transition-all cursor-pointer flex flex-col items-center justify-center gap-2 ${
                  onboardingRole === 'teacher'
                    ? 'border-[var(--qz-accent)] bg-[var(--qz-accent-soft)]'
                    : 'qz-border qz-well'
                }`}
              >
                <GraduationCap className="h-6 w-6 qz-accent-text" />
                <span className="text-sm font-semibold qz-text">Teacher</span>
              </button>
            </div>

            <div>
              <label
                htmlFor="onboarding-name"
                className="block text-xs font-medium qz-text-secondary mb-1.5"
              >
                Your Name
              </label>
              <input
                id="onboarding-name"
                type="text"
                required
                maxLength={100}
                value={initialName}
                onChange={(e) => setDisplayName(e.target.value)}
                placeholder="Full name"
                className="w-full min-h-[46px] rounded-2xl qz-input px-4 text-base"
              />
            </div>

            <Button
              type="submit"
              variant="primary"
              size="lg"
              fullWidth
              loading={authBusy}
              disabled={!initialName.trim()}
            >
              <span>Continue</span>
              <ArrowRight className="h-4 w-4" />
            </Button>

            <Button
              variant="ghost"
              size="sm"
              fullWidth
              onClick={() => void signOutUser()}
            >
              Switch Google account
            </Button>
          </motion.form>
        </main>
      </div>
    );
  }

  // Role-Selected Screen: Distinct Blue Student Identity vs Deep Navy + Crimson Teacher Identity
  if (view === 'student' || view === 'teacher') {
    const isStudent = view === 'student';
    return (
      <div
        data-role={view}
        className="min-h-dvh-ios flex flex-col justify-between qz-canvas pt-safe pb-safe transition-colors duration-200"
      >
        <header className="w-full max-w-md mx-auto px-5 pt-3 h-14 flex items-center justify-between">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => {
              clearAuthError();
              setView('landing');
            }}
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            <span>Roles</span>
          </Button>

          <div className="flex items-center gap-2">
            <img src="/logo-mark.png" alt="QUIZLY" className="h-6 w-6 rounded-md object-cover" />
            <span className="text-[11px] font-semibold tracking-[0.24em] uppercase qz-text">
              QUIZLY
            </span>
          </div>

          <Button
            variant="secondary"
            size="icon"
            onClick={onToggleTheme}
            aria-label="Toggle color theme"
          >
            {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
          </Button>
        </header>

        <main className="flex-1 w-full max-w-md mx-auto px-5 py-5 flex flex-col items-center justify-center gap-5">
          <motion.div
            key={view}
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.2 }}
            className="w-full space-y-5 text-center"
          >
            {pendingJoinCode && isStudent && (
              <div className="inline-flex items-center gap-2 rounded-full bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] px-4 py-1 text-xs font-medium qz-text">
                <span>Join Code:</span>
                <span className="font-mono-tabular font-bold tracking-wider qz-accent-text">
                  {pendingJoinCode}
                </span>
              </div>
            )}

            {/* Role Hero */}
            <div className="space-y-2">
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] px-3 py-1 text-[11px] font-semibold qz-accent-text">
                {isStudent ? (
                  <BookOpen className="h-3.5 w-3.5" />
                ) : (
                  <GraduationCap className="h-3.5 w-3.5" />
                )}
                <span>{isStudent ? 'Student Portal' : 'Educator Studio'}</span>
              </span>

              <h1 className="font-serif-editorial text-[34px] sm:text-[40px] font-semibold tracking-tight leading-[1.1] qz-text">
                {isStudent ? (
                  <>
                    Learn. Test.{' '}
                    <span className="italic underline decoration-[var(--qz-accent)]/60 underline-offset-6">
                      Improve.
                    </span>
                  </>
                ) : (
                  <>
                    Teach with{' '}
                    <span className="italic underline decoration-[var(--qz-accent)]/75 underline-offset-6">
                      clarity.
                    </span>
                  </>
                )}
              </h1>

              <p className="text-[13px] qz-text-secondary max-w-[290px] mx-auto leading-relaxed">
                {isStudent
                  ? 'Enter a 6-character code, complete timed quizzes, and track your mastery.'
                  : 'Turn lecture slides into live assessments and understand class performance.'}
              </p>
            </div>

            {/* Role-Specific Workflow Illustration */}
            <div className="flex justify-center py-1">
              {isStudent ? (
                <StudentWorkflowIllustration />
              ) : (
                <TeacherWorkflowIllustration />
              )}
            </div>

            {/* Clean Auth Card */}
            <div className="rounded-3xl qz-card p-5 space-y-4 text-left">
              <div className="grid grid-cols-2 p-1 rounded-full qz-segmented">
                <button
                  type="button"
                  onClick={() => setAuthMode('login')}
                  className={`min-h-[36px] rounded-full text-xs font-medium transition-colors cursor-pointer ${
                    authMode === 'login'
                      ? 'qz-segmented-active'
                      : 'qz-text-secondary'
                  }`}
                >
                  Sign In
                </button>
                <button
                  type="button"
                  onClick={() => setAuthMode('signup')}
                  className={`min-h-[36px] rounded-full text-xs font-medium transition-colors cursor-pointer ${
                    authMode === 'signup'
                      ? 'qz-segmented-active'
                      : 'qz-text-secondary'
                  }`}
                >
                  Create Account
                </button>
              </div>

              {authError && (
                <div className="rounded-2xl bg-[var(--qz-danger-soft)] border border-[var(--qz-danger)]/25 px-3.5 py-2.5 text-xs text-[var(--qz-danger)] leading-relaxed">
                  {authError}
                </div>
              )}

              <Button
                variant="primary"
                size="lg"
                fullWidth
                loading={authBusy}
                onClick={() => void signInWithGoogleForRole(view, authMode)}
              >
                {!authBusy && (
                  <svg className="h-4 w-4 shrink-0" viewBox="0 0 24 24" aria-hidden="true">
                    <path
                      fill="currentColor"
                      d="M21.35 11.1H12v2.92h5.35c-.23 1.48-1.69 4.35-5.35 4.35-3.22 0-5.85-2.67-5.85-5.95s2.63-5.95 5.85-5.95c1.83 0 3.06.78 3.76 1.45l2.57-2.48C16.68 3.9 14.55 3 12 3 7.03 3 3 7.03 3 12s4.03 9 9 9c5.2 0 8.64-3.65 8.64-8.8 0-.59-.06-1.04-.15-1.1z"
                    />
                  </svg>
                )}
                <span>
                  Continue as {isStudent ? 'Student' : 'Teacher'}
                </span>
              </Button>

              <p className="text-[11px] text-center qz-text-muted flex items-center justify-center gap-1.5">
                <CheckCircle2 className="h-3.5 w-3.5 text-[var(--qz-success)]" />
                <span>Google Sign-In · Role-protected workspace</span>
              </p>
            </div>
          </motion.div>
        </main>

        <div className="h-3" />
      </div>
    );
  }

  // Shared Neutral Landing Page (Three Clear Entry Points: Student, Teacher, Explore Demo)
  return (
    <div className="min-h-dvh-ios flex flex-col justify-between qz-canvas pt-safe pb-safe">
      <header className="w-full max-w-lg mx-auto px-5 pt-3 h-14 flex items-center justify-between">
        <div className="w-10" aria-hidden="true" />
        <div className="flex items-center gap-2">
          <img src="/logo-mark.png" alt="QUIZLY" className="h-6 w-6 rounded-md object-cover" />
          <span className="text-xs font-semibold tracking-[0.26em] uppercase qz-text">
            QUIZLY
          </span>
        </div>
        <Button
          variant="secondary"
          size="icon"
          onClick={onToggleTheme}
          aria-label="Toggle color theme"
        >
          {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
        </Button>
      </header>

      <main className="flex-1 w-full max-w-lg mx-auto px-5 py-4 flex flex-col items-center justify-center text-center gap-5">
        {pendingJoinCode && (
          <button
            type="button"
            onClick={() => setView('student')}
            className="rounded-full bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] px-4 py-1.5 text-xs font-medium qz-text inline-flex items-center gap-2 cursor-pointer"
          >
            <span>Quiz code ready:</span>
            <span className="font-mono-tabular font-bold tracking-wider qz-accent-text">
              {pendingJoinCode}
            </span>
          </button>
        )}

        {/* Official QUIZLY Brand Banner */}
        <motion.div
          initial={{ opacity: 0, y: 6 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.2 }}
          className="w-full max-w-[270px] rounded-2xl overflow-hidden border border-[var(--qz-border-strong)] shadow-[var(--qz-shadow-float)]"
        >
          <img
            src="/logo.jpg"
            alt="QUIZLY Official Logo"
            className="w-full h-auto block object-cover"
          />
        </motion.div>

        {/* Minimal Editorial Headline */}
        <motion.div
          initial={{ opacity: 0, y: 8 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.2 }}
          className="space-y-2.5"
        >
          <h1 className="font-serif-editorial text-[34px] sm:text-[42px] font-medium tracking-tight leading-[1.1] qz-text">
            One platform.
            <br />
            <span className="font-semibold italic">Built for both sides.</span>
          </h1>
          <p className="text-[13px] sm:text-sm qz-text-secondary max-w-xs mx-auto leading-relaxed">
            Teachers craft AI assessments. Students join and master every topic.
          </p>
        </motion.div>

        {/* Visual Storytelling Illustration */}
        <motion.div
          initial={{ opacity: 0, scale: 0.97 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ duration: 0.24, delay: 0.04 }}
          className="w-full flex justify-center"
        >
          <LandingWorkflowIllustration />
        </motion.div>

        {/* Role Entry Points: Student (Blue) & Teacher (Navy + Crimson) */}
        <div className="w-full grid grid-cols-2 gap-3">
          <button
            type="button"
            onClick={() => {
              clearAuthError();
              setView('student');
            }}
            className="group rounded-3xl qz-card p-5 text-left border border-[#5F7F98]/30 hover:border-[#5F7F98] bg-[#08131F]/70 dark:bg-[#0D1D2D]/85 transition-all cursor-pointer active:scale-[0.985]"
          >
            <div className="flex items-center justify-between">
              <div className="h-10 w-10 rounded-2xl bg-[#2E4F6B]/35 border border-[#A9BDC9]/30 text-[#A9BDC9] flex items-center justify-center">
                <BookOpen className="h-5 w-5" />
              </div>
              <ArrowRight className="h-4 w-4 text-[#A9BDC9] opacity-70 group-hover:translate-x-0.5 transition-transform" />
            </div>
            <h2 className="mt-4 font-display text-base font-bold text-[#E8EFF3]">
              Student
            </h2>
            <p className="mt-0.5 text-xs text-[#A9BDC9]">
              Join &amp; review scores
            </p>
          </button>

          <button
            type="button"
            onClick={() => {
              clearAuthError();
              setView('teacher');
            }}
            className="group rounded-3xl qz-card p-5 text-left border border-[#C50337]/35 hover:border-[#C50337] bg-[#021C4F]/90 transition-all cursor-pointer active:scale-[0.985]"
          >
            <div className="flex items-center justify-between">
              <div className="h-10 w-10 rounded-2xl bg-[#C50337]/25 border border-[#C50337]/45 text-[#F4F6FB] flex items-center justify-center">
                <GraduationCap className="h-5 w-5" />
              </div>
              <ArrowRight className="h-4 w-4 text-[#F03E66] opacity-85 group-hover:translate-x-0.5 transition-transform" />
            </div>
            <h2 className="mt-4 font-display text-base font-bold text-[#F4F6FB]">
              Teacher
            </h2>
            <p className="mt-0.5 text-xs text-[#BDCAE2]">
              Create &amp; analyze
            </p>
          </button>
        </div>

        {/* Third Entry Point: Explore Guest Demo */}
        <Button
          variant="secondary"
          size="lg"
          fullWidth
          onClick={() => setView('demo')}
        >
          <Play className="h-4 w-4 fill-current qz-accent-text" />
          <span>Explore Demo</span>
        </Button>
      </main>

      <div className="h-3" />
    </div>
  );
};
