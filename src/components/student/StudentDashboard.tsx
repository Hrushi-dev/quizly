import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  ArrowRight,
  CheckCircle2,
  Clock,
  Hash,
  History,
  Home,
  Play,
  RotateCcw,
  Settings,
  X,
} from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import type { ThemePreference } from '../../hooks/useTheme';
import {
  getStudentAttemptsForQuiz,
  listStudentAttempts,
  lookupQuizByJoinCode,
  timestampToMillis,
} from '../../lib/firestoreService';
import type {
  QuizAttemptDocument,
  QuizDocument,
  UserProfile,
} from '../../types/quiz';
import { AppShell, type NavTabItem } from '../layout/AppShell';
import { SettingsView } from '../settings/SettingsView';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { EmptyState } from '../ui/EmptyState';
import { StudentWorkflowIllustration } from '../ui/RoleIllustrations';
import { ScoreRing } from '../ui/ScoreRing';
import { DashboardSkeleton } from '../ui/Skeleton';
import { QuizResults } from './QuizResults';
import { QuizRunner } from './QuizRunner';

interface StudentDashboardProps {
  profile: UserProfile;
  isDark: boolean;
  themePreference: ThemePreference;
  onChangeTheme: (pref: ThemePreference) => void;
  onToggleTheme: () => void;
  onNotify: (message: string) => void;
}

const STUDENT_TABS: NavTabItem[] = [
  { id: 'join', label: 'Join Quiz', icon: Home },
  { id: 'history', label: 'History', icon: History },
  { id: 'settings', label: 'Settings', icon: Settings },
];

function getTimeGreeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 18) return 'Good afternoon';
  return 'Good evening';
}

function readStudentCache(uid: string): QuizAttemptDocument[] | null {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.sessionStorage.getItem(`quizly_student_hist_${uid}`);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as QuizAttemptDocument[]) : null;
  } catch {
    return null;
  }
}

function writeStudentCache(uid: string, rows: QuizAttemptDocument[]): void {
  if (typeof window === 'undefined') return;
  try {
    window.sessionStorage.setItem(
      `quizly_student_hist_${uid}`,
      JSON.stringify(rows)
    );
  } catch {
    // Ignore storage quota restrictions
  }
}

export const StudentDashboard: React.FC<StudentDashboardProps> = ({
  profile,
  isDark,
  themePreference,
  onChangeTheme,
  onToggleTheme,
  onNotify,
}) => {
  const { pendingJoinCode, clearPendingJoinCode } = useAuth();
  const initialHistory = useMemo(() => readStudentCache(profile.uid), [profile.uid]);
  const [activeTab, setActiveTab] = useState<string>('join');
  const [codeInput, setCodeInput] = useState(pendingJoinCode || '');
  const [codeFocused, setCodeFocused] = useState(false);
  const [lookingUp, setLookingUp] = useState(false);
  const [lookupError, setLookupError] = useState<string | null>(null);
  const [foundQuiz, setFoundQuiz] = useState<{
    quiz: QuizDocument;
    priorAttempts: QuizAttemptDocument[];
  } | null>(null);

  const [activeQuiz, setActiveQuiz] = useState<QuizDocument | null>(null);
  const [selectedAttempt, setSelectedAttempt] =
    useState<QuizAttemptDocument | null>(null);
  const [history, setHistory] = useState<QuizAttemptDocument[]>(
    () => initialHistory ?? []
  );
  const [loadingHistory, setLoadingHistory] = useState(() => !initialHistory);

  const loadHistory = useCallback(
    async (silent = false) => {
      if (!silent) setLoadingHistory(true);
      try {
        const rows = await listStudentAttempts(profile.uid);
        setHistory(rows);
        writeStudentCache(profile.uid, rows);
      } finally {
        setLoadingHistory(false);
      }
    },
    [profile.uid]
  );

  useEffect(() => {
    void loadHistory(Boolean(initialHistory));
  }, [loadHistory, initialHistory]);

  const studentStats = useMemo(() => {
    if (history.length === 0) return null;
    const avg = Math.round(
      history.reduce((sum, item) => sum + item.percentage, 0) / history.length
    );
    const best = Math.max(...history.map((item) => item.percentage));
    return { count: history.length, avg, best };
  }, [history]);

  const recentQuizCodes = useMemo(() => {
    const seen = new Set<string>();
    const list: Array<{
      quizId: string;
      quizTitle: string;
      joinCode: string;
      lastPct: number;
    }> = [];
    for (const att of history) {
      if (!seen.has(att.joinCode)) {
        seen.add(att.joinCode);
        list.push({
          quizId: att.quizId,
          quizTitle: att.quizTitle,
          joinCode: att.joinCode,
          lastPct: att.percentage,
        });
      }
      if (list.length >= 4) break;
    }
    return list;
  }, [history]);

  const performLookup = useCallback(
    async (rawCode: string) => {
      const clean = rawCode
        .trim()
        .toUpperCase()
        .replace(/[^A-Z0-9]/g, '')
        .slice(0, 6);
      setCodeInput(clean);
      setLookupError(null);
      setFoundQuiz(null);

      if (clean.length !== 6) {
        setLookupError('Enter a 6-character code.');
        return;
      }

      setLookingUp(true);
      try {
        const match = await lookupQuizByJoinCode(clean);
        if (!match) {
          setLookupError('No active quiz found for that code.');
          return;
        }
        const priorAttempts = !loadingHistory
          ? history.filter((a) => a.quizId === match.quiz.id)
          : await getStudentAttemptsForQuiz(profile.uid, match.quiz.id);
        setFoundQuiz({ quiz: match.quiz, priorAttempts });
        if (pendingJoinCode === clean) {
          clearPendingJoinCode();
        }
      } catch (err) {
        setLookupError(
          err instanceof Error ? err.message : 'Unable to look up quiz.'
        );
      } finally {
        setLookingUp(false);
      }
    },
    [profile.uid, pendingJoinCode, clearPendingJoinCode, loadingHistory, history]
  );

  useEffect(() => {
    if (pendingJoinCode && pendingJoinCode.length === 6) {
      setCodeInput(pendingJoinCode);
      void performLookup(pendingJoinCode);
    }
  }, [pendingJoinCode, performLookup]);

  const handleJoinSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    void performLookup(codeInput);
  };

  if (activeQuiz) {
    return (
      <QuizRunner
        quiz={activeQuiz}
        student={profile}
        onExit={() => setActiveQuiz(null)}
        onComplete={(attempt) => {
          setActiveQuiz(null);
          setFoundQuiz(null);
          setCodeInput('');
          setSelectedAttempt(attempt);
          setHistory((prev) => {
            const next = [attempt, ...prev.filter((a) => a.id !== attempt.id)];
            writeStudentCache(profile.uid, next);
            return next;
          });
          onNotify(`Scored ${attempt.percentage}%`);
        }}
      />
    );
  }

  const pageTitle = selectedAttempt
    ? 'Quiz Results'
    : activeTab === 'history'
      ? 'Quiz History'
      : activeTab === 'settings'
        ? 'Settings'
        : undefined;

  const attemptsRemaining =
    foundQuiz && foundQuiz.quiz.attemptLimit > 0
      ? Math.max(0, foundQuiz.quiz.attemptLimit - foundQuiz.priorAttempts.length)
      : null;

  return (
    <AppShell
      profile={profile}
      tabs={STUDENT_TABS}
      activeTab={activeTab}
      onSelectTab={(tab) => {
        setSelectedAttempt(null);
        setActiveTab(tab);
      }}
      greeting={!selectedAttempt && activeTab === 'join' ? getTimeGreeting() : undefined}
      title={pageTitle}
      isDark={isDark}
      onToggleTheme={onToggleTheme}
    >
      {selectedAttempt ? (
        <QuizResults
          attempt={selectedAttempt}
          onBack={() => setSelectedAttempt(null)}
          backLabel="Back"
        />
      ) : activeTab === 'join' ? (
        <div className="space-y-5">
          {/* Student Blue Hero Banner */}
          <section className="rounded-3xl qz-student-banner p-5 sm:p-6 flex items-center justify-between gap-4 overflow-hidden">
            <div className="space-y-1.5 min-w-0">
              <span className="inline-flex items-center rounded-full bg-white/15 px-2.5 py-0.5 text-[11px] font-semibold">
                Student Workspace
              </span>
              <h2 className="font-serif-editorial text-2xl sm:text-3xl font-semibold leading-tight">
                Learn. Test. Improve.
              </h2>
              <p className="text-xs opacity-85">
                Enter your teacher’s 6-character code to begin.
              </p>
            </div>
            <div className="hidden sm:block shrink-0 w-44">
              <StudentWorkflowIllustration />
            </div>
          </section>

          {/* Primary Action: Join Quiz Card */}
          <section className="rounded-3xl qz-card p-5 sm:p-6 space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Hash className="h-4 w-4 qz-accent-text" />
                <h2 className="font-display text-base font-bold qz-text">
                  Join Quiz
                </h2>
              </div>
              {codeInput.length > 0 && (
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => {
                    setCodeInput('');
                    setFoundQuiz(null);
                    setLookupError(null);
                  }}
                >
                  <X className="h-3.5 w-3.5" />
                  <span>Clear</span>
                </Button>
              )}
            </div>

            <form onSubmit={handleJoinSubmit} className="space-y-4">
              <div className="relative">
                <label htmlFor="student-join-code" className="sr-only">
                  6-character Join Code
                </label>

                <input
                  id="student-join-code"
                  type="text"
                  inputMode="text"
                  autoCapitalize="characters"
                  autoCorrect="off"
                  spellCheck={false}
                  maxLength={6}
                  value={codeInput}
                  onFocus={() => setCodeFocused(true)}
                  onBlur={() => setCodeFocused(false)}
                  onChange={(e) => {
                    const clean = e.target.value
                      .toUpperCase()
                      .replace(/[^A-Z0-9]/g, '')
                      .slice(0, 6);
                    setCodeInput(clean);
                    if (lookupError) setLookupError(null);
                    if (clean.length === 6 && clean !== codeInput && !lookingUp) {
                      void performLookup(clean);
                    }
                  }}
                  aria-label="6-character join code"
                  className="absolute inset-0 z-10 h-full w-full opacity-0 cursor-text"
                />

                <div aria-hidden="true" className="grid grid-cols-6 gap-2">
                  {[0, 1, 2, 3, 4, 5].map((idx) => {
                    const char = codeInput[idx] || '';
                    const isActiveSlot =
                      codeFocused &&
                      (idx === codeInput.length ||
                        (codeInput.length === 6 && idx === 5));
                    return (
                      <div
                        key={idx}
                        className={`h-14 rounded-2xl flex items-center justify-center font-mono-tabular text-2xl font-bold border transition-colors ${
                          isActiveSlot
                            ? 'border-[var(--qz-accent)] bg-[var(--qz-accent-soft)] qz-text'
                            : char
                              ? 'border-[var(--qz-border-strong)] bg-[var(--qz-surface-elevated)] qz-text'
                              : 'qz-border qz-well qz-text-muted opacity-75'
                        }`}
                      >
                        {char || '·'}
                      </div>
                    );
                  })}
                </div>
              </div>

              {lookupError && (
                <div
                  role="alert"
                  className="rounded-2xl bg-[var(--qz-danger-soft)] px-4 py-2.5 text-xs text-[var(--qz-danger)]"
                >
                  {lookupError}
                </div>
              )}

              <Button
                type="submit"
                variant="primary"
                size="lg"
                fullWidth
                loading={lookingUp}
                disabled={codeInput.length < 6}
              >
                <span>{lookingUp ? 'Finding Quiz...' : 'Find Quiz'}</span>
                {!lookingUp && <ArrowRight className="h-4 w-4" />}
              </Button>
            </form>
          </section>

          {/* Quiz Instructions & Pre-Start Confirmation */}
          {foundQuiz && (
            <section className="rounded-3xl qz-card border-[var(--qz-accent-border)] p-5 sm:p-6 space-y-4">
              <div>
                <Badge tone="accent">{foundQuiz.quiz.teacherName}</Badge>
                <h3 className="mt-2 font-display text-lg font-bold qz-text">
                  {foundQuiz.quiz.title}
                </h3>
                {foundQuiz.quiz.description && (
                  <p className="mt-1 text-xs qz-text-secondary leading-relaxed">
                    {foundQuiz.quiz.description}
                  </p>
                )}
              </div>

              <div className="grid grid-cols-3 gap-2.5 text-center">
                <div className="rounded-2xl qz-well p-3">
                  <span className="block font-mono-tabular text-base font-bold qz-text">
                    {foundQuiz.quiz.questions.length}
                  </span>
                  <span className="text-[11px] qz-text-muted">Questions</span>
                </div>
                <div className="rounded-2xl qz-well p-3">
                  <span className="block font-mono-tabular text-base font-bold qz-text">
                    {foundQuiz.quiz.timeLimitMinutes > 0
                      ? `${foundQuiz.quiz.timeLimitMinutes}m`
                      : '∞'}
                  </span>
                  <span className="text-[11px] qz-text-muted">Timer</span>
                </div>
                <div className="rounded-2xl qz-well p-3">
                  <span className="block font-mono-tabular text-base font-bold qz-text">
                    {attemptsRemaining === null ? '∞' : attemptsRemaining}
                  </span>
                  <span className="text-[11px] qz-text-muted">Left</span>
                </div>
              </div>

              {attemptsRemaining === 0 ? (
                foundQuiz.priorAttempts[0] ? (
                  <Button
                    variant="secondary"
                    size="lg"
                    fullWidth
                    onClick={() => setSelectedAttempt(foundQuiz.priorAttempts[0])}
                  >
                    View Released Result ({foundQuiz.priorAttempts[0].percentage}%)
                  </Button>
                ) : null
              ) : (
                <Button
                  variant="primary"
                  size="lg"
                  fullWidth
                  onClick={() => setActiveQuiz(foundQuiz.quiz)}
                >
                  <Play className="h-4 w-4 fill-current" />
                  <span>Start Quiz</span>
                </Button>
              )}
            </section>
          )}

          {/* Quiz Results Summary */}
          {studentStats && (
            <section className="rounded-3xl qz-card p-5 flex items-center gap-5">
              <ScoreRing
                percentage={studentStats.avg}
                size={96}
                strokeWidth={8}
                label="Average"
              />
              <div className="flex-1 grid grid-cols-2 gap-2.5">
                <div className="rounded-2xl qz-well p-3 text-center">
                  <span className="font-mono-tabular text-lg font-bold text-[var(--qz-success)]">
                    {studentStats.best}%
                  </span>
                  <span className="block text-[11px] qz-text-muted">Best</span>
                </div>
                <div className="rounded-2xl qz-well p-3 text-center">
                  <span className="font-mono-tabular text-lg font-bold qz-text">
                    {studentStats.count}
                  </span>
                  <span className="block text-[11px] qz-text-muted">Completed</span>
                </div>
              </div>
            </section>
          )}

          {/* My Quizzes (Quick Reopen) */}
          {recentQuizCodes.length > 0 && !foundQuiz && (
            <section className="space-y-2.5">
              <div className="flex items-center justify-between">
                <h3 className="font-display text-sm font-semibold qz-text">
                  My Quizzes
                </h3>
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => setActiveTab('history')}
                >
                  <span>Quiz History</span>
                  <ArrowRight className="h-3.5 w-3.5" />
                </Button>
              </div>
              <div className="space-y-2">
                {recentQuizCodes.map((item) => (
                  <div
                    key={item.joinCode}
                    className="rounded-2xl qz-card p-3.5 flex items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="h-10 w-10 rounded-xl qz-well flex items-center justify-center shrink-0 qz-accent-text">
                        <CheckCircle2 className="h-4 w-4" />
                      </div>
                      <div className="min-w-0">
                        <p className="text-sm font-semibold qz-text truncate">
                          {item.quizTitle}
                        </p>
                        <p className="text-xs qz-text-muted font-mono-tabular">
                          {item.joinCode} · {item.lastPct}%
                        </p>
                      </div>
                    </div>
                    <Button
                      variant="secondary"
                      size="sm"
                      onClick={() => void performLookup(item.joinCode)}
                    >
                      <RotateCcw className="h-3.5 w-3.5" />
                      <span>Open</span>
                    </Button>
                  </div>
                ))}
              </div>
            </section>
          )}
        </div>
      ) : activeTab === 'history' ? (
        <div className="space-y-3">
          {loadingHistory ? (
            <DashboardSkeleton />
          ) : history.length === 0 ? (
            <EmptyState
              illustration="history"
              title="No quiz history yet"
              description="Join a quiz using a 6-character code to view your results and AI feedback."
              actionLabel="Join Quiz"
              onAction={() => setActiveTab('join')}
            />
          ) : (
            history.map((att) => {
              const ms = timestampToMillis(att.submittedAt);
              const dateLabel = ms
                ? new Date(ms).toLocaleDateString(undefined, {
                    month: 'short',
                    day: 'numeric',
                  })
                : 'Today';
              const mins = Math.floor(att.durationSeconds / 60);
              const secs = att.durationSeconds % 60;

              return (
                <button
                  key={att.id}
                  type="button"
                  onClick={() => setSelectedAttempt(att)}
                  className="w-full rounded-2xl qz-card p-4 flex items-center justify-between gap-3 text-left hover:border-[var(--qz-accent)] transition-colors cursor-pointer"
                >
                  <div className="min-w-0">
                    <p className="font-display text-sm font-semibold qz-text truncate">
                      {att.quizTitle}
                    </p>
                    <p className="mt-0.5 text-xs qz-text-muted font-mono-tabular flex items-center gap-1.5">
                      <span>{dateLabel}</span>
                      <span>·</span>
                      <Clock className="h-3 w-3" />
                      <span>
                        {mins}m {secs}s
                      </span>
                    </p>
                  </div>

                  <Badge
                    tone={att.percentage >= 70 ? 'success' : 'danger'}
                    className="font-mono-tabular shrink-0"
                  >
                    {att.percentage}%
                  </Badge>
                </button>
              );
            })
          )}
        </div>
      ) : (
        <SettingsView
          themePreference={themePreference}
          onChangeTheme={onChangeTheme}
          onNotify={onNotify}
        />
      )}
    </AppShell>
  );
};
