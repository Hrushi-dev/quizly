import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Activity,
  BarChart3,
  Copy,
  Edit3,
  Eye,
  FileText,
  Home,
  Plus,
  Radio,
  Search,
  Settings,
  Share2,
  Sparkles,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import type { ThemePreference } from '../../hooks/useTheme';
import { copyTextSafely } from '../../lib/api';
import {
  deleteQuizAndJoinCode,
  listAllTeacherAttempts,
  listTeacherQuizzes,
  saveQuizWithJoinCode,
  timestampToMillis,
} from '../../lib/firestoreService';
import type {
  QuizAttemptDocument,
  QuizDocument,
  QuizDraft,
  UserProfile,
} from '../../types/quiz';
import { AppShell, type NavTabItem } from '../layout/AppShell';
import { SettingsView } from '../settings/SettingsView';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { EmptyState } from '../ui/EmptyState';
import { ModalSheet } from '../ui/ModalSheet';
import { TeacherWorkflowIllustration } from '../ui/RoleIllustrations';
import { DashboardSkeleton } from '../ui/Skeleton';
import { QuizAnalytics } from './QuizAnalytics';
import { QuizEditor } from './QuizEditor';
import { QuizGenerator } from './QuizGenerator';
import { QuizPreviewModal } from './QuizPreviewModal';
import { QuizShareSheet } from './QuizShareSheet';

interface TeacherDashboardProps {
  profile: UserProfile;
  isDark: boolean;
  themePreference: ThemePreference;
  onChangeTheme: (pref: ThemePreference) => void;
  onToggleTheme: () => void;
  onNotify: (message: string) => void;
}

const TEACHER_TABS: NavTabItem[] = [
  { id: 'quizzes', label: 'My Quizzes', icon: Home },
  { id: 'analytics', label: 'Analytics', icon: BarChart3 },
  { id: 'create', label: 'Create Quiz', icon: Plus, isCenterAction: true },
  { id: 'settings', label: 'Settings', icon: Settings },
];

function readTeacherCache(uid: string): {
  quizzes: QuizDocument[];
  attempts: QuizAttemptDocument[];
} | null {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.sessionStorage.getItem(`quizly_teacher_ws_${uid}`);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as {
      quizzes?: QuizDocument[];
      attempts?: QuizAttemptDocument[];
    };
    if (Array.isArray(parsed.quizzes) && Array.isArray(parsed.attempts)) {
      return { quizzes: parsed.quizzes, attempts: parsed.attempts };
    }
    return null;
  } catch {
    return null;
  }
}

function writeTeacherCache(
  uid: string,
  quizzes: QuizDocument[],
  attempts: QuizAttemptDocument[]
): void {
  if (typeof window === 'undefined') return;
  try {
    window.sessionStorage.setItem(
      `quizly_teacher_ws_${uid}`,
      JSON.stringify({ quizzes, attempts })
    );
  } catch {
    // Ignore storage quota restrictions
  }
}

export const TeacherDashboard: React.FC<TeacherDashboardProps> = ({
  profile,
  isDark,
  themePreference,
  onChangeTheme,
  onToggleTheme,
  onNotify,
}) => {
  const initialCache = useMemo(() => readTeacherCache(profile.uid), [profile.uid]);
  const [activeTab, setActiveTab] = useState<string>('quizzes');
  const [quizzes, setQuizzes] = useState<QuizDocument[]>(
    () => initialCache?.quizzes ?? []
  );
  const [allAttempts, setAllAttempts] = useState<QuizAttemptDocument[]>(
    () => initialCache?.attempts ?? []
  );
  const [loadingQuizzes, setLoadingQuizzes] = useState(() => !initialCache);
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState<'all' | 'published' | 'draft'>('all');
  const [editingDraft, setEditingDraft] = useState<QuizDraft | null>(null);
  const [savingQuiz, setSavingQuiz] = useState(false);
  const [shareQuiz, setShareQuiz] = useState<QuizDocument | null>(null);
  const [previewQuiz, setPreviewQuiz] = useState<QuizDocument | null>(null);
  const [analyticsQuizId, setAnalyticsQuizId] = useState<string | null>(null);
  const [quizToDelete, setQuizToDelete] = useState<QuizDocument | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadWorkspace = useCallback(
    async (silent = false) => {
      if (!silent) setLoadingQuizzes(true);
      try {
        const [quizRows, attemptRows] = await Promise.all([
          listTeacherQuizzes(profile.uid),
          listAllTeacherAttempts(profile.uid),
        ]);
        setQuizzes(quizRows);
        setAllAttempts(attemptRows);
        writeTeacherCache(profile.uid, quizRows, attemptRows);
      } finally {
        setLoadingQuizzes(false);
      }
    },
    [profile.uid]
  );

  useEffect(() => {
    void loadWorkspace(Boolean(initialCache));
  }, [loadWorkspace, initialCache]);

  const attemptsByQuiz = useMemo(() => {
    const map = new Map<string, { count: number; avgPct: number }>();
    const grouped = new Map<string, number[]>();
    for (const att of allAttempts) {
      const list = grouped.get(att.quizId) || [];
      list.push(att.percentage);
      grouped.set(att.quizId, list);
    }
    for (const [quizId, scores] of grouped.entries()) {
      const avgPct = Math.round(
        scores.reduce((sum, val) => sum + val, 0) / scores.length
      );
      map.set(quizId, { count: scores.length, avgPct });
    }
    return map;
  }, [allAttempts]);

  const stats = useMemo(() => {
    const published = quizzes.filter((q) => q.isPublished).length;
    const totalSubmissions = allAttempts.length;
    const uniqueStudents = new Set(allAttempts.map((a) => a.studentId)).size;
    const overallAvg =
      totalSubmissions > 0
        ? Math.round(
            allAttempts.reduce((sum, a) => sum + a.percentage, 0) /
              totalSubmissions
          )
        : null;
    return {
      totalQuizzes: quizzes.length,
      published,
      totalSubmissions,
      uniqueStudents,
      overallAvg,
    };
  }, [quizzes, allAttempts]);

  const liveSessions = useMemo(
    () => quizzes.filter((q) => q.isPublished).slice(0, 4),
    [quizzes]
  );

  const recentActivity = useMemo(
    () =>
      [...allAttempts]
        .sort(
          (a, b) =>
            timestampToMillis(b.submittedAt) - timestampToMillis(a.submittedAt)
        )
        .slice(0, 5),
    [allAttempts]
  );

  const filteredQuizzes = useMemo(() => {
    const qLower = searchQuery.trim().toLowerCase();
    return quizzes.filter((quiz) => {
      if (statusFilter === 'published' && !quiz.isPublished) return false;
      if (statusFilter === 'draft' && quiz.isPublished) return false;
      if (!qLower) return true;
      return (
        quiz.title.toLowerCase().includes(qLower) ||
        quiz.joinCode.toLowerCase().includes(qLower)
      );
    });
  }, [quizzes, searchQuery, statusFilter]);

  const handleSaveQuiz = async (draft: QuizDraft, publish: boolean) => {
    setSavingQuiz(true);
    try {
      const saved = await saveQuizWithJoinCode(profile, {
        ...draft,
        isPublished: publish,
      });
      setQuizzes((prev) => {
        const next = [saved, ...prev.filter((q) => q.id !== saved.id)];
        writeTeacherCache(profile.uid, next, allAttempts);
        return next;
      });
      setEditingDraft(null);
      setActiveTab('quizzes');
      if (publish) {
        setShareQuiz(saved);
        onNotify(`Published · Code ${saved.joinCode}`);
      } else {
        onNotify('Draft saved.');
      }
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Failed to save quiz.');
    } finally {
      setSavingQuiz(false);
    }
  };

  const handleOpenEdit = (quiz: QuizDocument) => {
    setEditingDraft({
      id: quiz.id,
      title: quiz.title,
      description: quiz.description,
      sourceSummary: quiz.sourceSummary,
      difficulty: quiz.difficulty,
      questionType: quiz.questionType,
      timeLimitMinutes: quiz.timeLimitMinutes,
      attemptLimit: quiz.attemptLimit,
      randomizeOrder: quiz.randomizeOrder,
      isPublished: quiz.isPublished,
      joinCode: quiz.joinCode,
      questions: quiz.questions,
    });
    setActiveTab('create');
  };

  const handleConfirmDelete = async () => {
    if (!quizToDelete) return;
    const deletedId = quizToDelete.id;
    setDeleting(true);
    try {
      await deleteQuizAndJoinCode(quizToDelete);
      if (analyticsQuizId === deletedId) setAnalyticsQuizId(null);
      setQuizToDelete(null);
      const nextQuizzes = quizzes.filter((q) => q.id !== deletedId);
      const nextAttempts = allAttempts.filter((a) => a.quizId !== deletedId);
      setQuizzes(nextQuizzes);
      setAllAttempts(nextAttempts);
      writeTeacherCache(profile.uid, nextQuizzes, nextAttempts);
      onNotify('Quiz deleted.');
    } finally {
      setDeleting(false);
    }
  };

  const selectedAnalyticsQuiz =
    quizzes.find((q) => q.id === analyticsQuizId) || quizzes[0] || null;
  const firstName = profile.displayName.trim().split(/\s+/)[0] || 'Educator';

  return (
    <AppShell
      profile={profile}
      tabs={TEACHER_TABS}
      activeTab={activeTab}
      onSelectTab={(tab) => {
        if (tab !== 'create') setEditingDraft(null);
        setActiveTab(tab);
      }}
      isDark={isDark}
      onToggleTheme={onToggleTheme}
      headerRight={
        activeTab !== 'create' ? (
          <Button
            variant="primary"
            size="sm"
            onClick={() => {
              setEditingDraft(null);
              setActiveTab('create');
            }}
          >
            <Plus className="h-3.5 w-3.5" />
            <span className="hidden sm:inline">Create Quiz</span>
          </Button>
        ) : undefined
      }
    >
      {/* MY QUIZZES / STUDIO HOME */}
      {activeTab === 'quizzes' && (
        <div className="space-y-6">
          {/* Teacher Hero Banner (Deep Navy #021C4F -> Crimson #C50337) */}
          <section className="rounded-3xl qz-teacher-banner p-6 sm:p-7 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-5">
            <div className="space-y-2.5 max-w-md">
              <span className="inline-flex items-center rounded-full bg-white/15 px-3 py-0.5 text-[11px] font-semibold tracking-wide">
                Educator Studio · {firstName}
              </span>
              <h1 className="font-serif-editorial text-3xl sm:text-4xl font-semibold leading-tight">
                Teach with clarity.
              </h1>
              <p className="text-xs sm:text-sm text-white/85">
                Build assessments from lecture decks, manage live join codes, and
                review class performance.
              </p>
              <div className="pt-1 flex flex-wrap gap-2.5">
                <button
                  type="button"
                  onClick={() => {
                    setEditingDraft(null);
                    setActiveTab('create');
                  }}
                  className="min-h-[42px] px-5 rounded-full bg-white text-[#021C4F] font-semibold text-sm inline-flex items-center gap-2 hover:bg-[#F4F6FB] transition-colors cursor-pointer"
                >
                  <Sparkles className="h-4 w-4 text-[#C50337]" />
                  <span>Create Quiz</span>
                </button>
                {quizzes.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setActiveTab('analytics')}
                    className="min-h-[42px] px-4 rounded-full bg-white/12 border border-white/25 text-white font-medium text-sm inline-flex items-center gap-2 hover:bg-white/20 transition-colors cursor-pointer"
                  >
                    <BarChart3 className="h-4 w-4" />
                    <span>Analytics</span>
                  </button>
                )}
              </div>
            </div>

            <div className="hidden md:block shrink-0 w-56">
              <TeacherWorkflowIllustration />
            </div>
          </section>

          {loadingQuizzes ? (
            <DashboardSkeleton />
          ) : quizzes.length === 0 ? (
            <EmptyState
              illustration="quizzes"
              title="Create your first AI quiz"
              description="Upload a lecture PDF or PowerPoint deck to generate editable questions and a 6-character join code."
              actionLabel="Create Quiz"
              onAction={() => {
                setEditingDraft(null);
                setActiveTab('create');
              }}
            />
          ) : (
            <>
              {/* Structured KPI Metrics */}
              <section
                aria-label="Teacher studio summary"
                className="grid grid-cols-2 lg:grid-cols-4 gap-3"
              >
                <div className="rounded-2xl qz-card p-4">
                  <p className="text-xs qz-text-muted">My Quizzes</p>
                  <p className="mt-1.5 font-mono-tabular text-2xl font-bold qz-text">
                    {stats.totalQuizzes}
                  </p>
                </div>
                <div className="rounded-2xl qz-card p-4">
                  <p className="text-xs qz-text-muted">Live Sessions</p>
                  <p className="mt-1.5 font-mono-tabular text-2xl font-bold qz-accent-text">
                    {stats.published}
                  </p>
                </div>
                <div className="rounded-2xl qz-card p-4">
                  <p className="text-xs qz-text-muted">Submissions</p>
                  <p className="mt-1.5 font-mono-tabular text-2xl font-bold qz-text">
                    {stats.totalSubmissions}
                  </p>
                </div>
                <div className="rounded-2xl qz-card p-4">
                  <p className="text-xs qz-text-muted">Class Average</p>
                  <p className="mt-1.5 font-mono-tabular text-2xl font-bold text-[var(--qz-success)]">
                    {stats.overallAvg !== null ? `${stats.overallAvg}%` : '—'}
                  </p>
                </div>
              </section>

              {/* Main Structured 12-Col Studio */}
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
                {/* Left 8 Cols: My Quizzes */}
                <div className="lg:col-span-8 space-y-3.5">
                  <div className="flex items-center justify-between gap-2 flex-wrap">
                    <div className="flex items-center gap-2 overflow-x-auto">
                      {(
                        [
                          { id: 'all', label: `All (${quizzes.length})` },
                          { id: 'published', label: 'Published' },
                          { id: 'draft', label: 'Drafts' },
                        ] as const
                      ).map((item) => (
                        <button
                          key={item.id}
                          type="button"
                          onClick={() => setStatusFilter(item.id)}
                          className={`min-h-[34px] px-3.5 rounded-full text-xs font-medium whitespace-nowrap transition-colors cursor-pointer ${
                            statusFilter === item.id
                              ? 'qz-btn-primary'
                              : 'qz-card qz-text-secondary hover:qz-text'
                          }`}
                        >
                          {item.label}
                        </button>
                      ))}
                    </div>

                    <Button
                      variant="secondary"
                      size="sm"
                      onClick={() => setSearchOpen((s) => !s)}
                    >
                      <Search className="h-3.5 w-3.5" />
                      <span>Search</span>
                    </Button>
                  </div>

                  {searchOpen && (
                    <div className="relative">
                      <Search className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 qz-text-muted" />
                      <input
                        type="search"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        placeholder="Search quiz title or join code..."
                        className="w-full min-h-[42px] rounded-full qz-input pl-10 pr-10 text-sm"
                      />
                      {searchQuery && (
                        <button
                          type="button"
                          onClick={() => setSearchQuery('')}
                          aria-label="Clear search"
                          className="absolute right-2 top-1/2 -translate-y-1/2 h-8 w-8 flex items-center justify-center qz-text-muted cursor-pointer"
                        >
                          <X className="h-4 w-4" />
                        </button>
                      )}
                    </div>
                  )}

                  {filteredQuizzes.length === 0 ? (
                    <EmptyState
                      illustration="search"
                      title="No matching quizzes"
                      description="Reset your search or status filter."
                      actionLabel="Reset"
                      onAction={() => {
                        setSearchQuery('');
                        setStatusFilter('all');
                      }}
                    />
                  ) : (
                    <div className="space-y-3">
                      {filteredQuizzes.map((quiz) => {
                        const updatedMs = timestampToMillis(quiz.updatedAt);
                        const dateLabel = updatedMs
                          ? new Date(updatedMs).toLocaleDateString(undefined, {
                              month: 'short',
                              day: 'numeric',
                            })
                          : 'Today';
                        const participation = attemptsByQuiz.get(quiz.id);

                        return (
                          <article
                            key={quiz.id}
                            className="rounded-2xl qz-card p-4 sm:p-5 space-y-3.5"
                          >
                            <div className="flex items-start justify-between gap-3">
                              <div className="flex items-start gap-3 min-w-0">
                                <div className="h-10 w-10 rounded-xl qz-well border qz-border flex items-center justify-center shrink-0 qz-accent-text mt-0.5">
                                  <FileText className="h-4 w-4" />
                                </div>
                                <div className="min-w-0">
                                  <div className="flex items-center gap-2 flex-wrap">
                                    <Badge tone={quiz.isPublished ? 'success' : 'neutral'}>
                                      {quiz.isPublished ? 'Live' : 'Draft'}
                                    </Badge>
                                    <span className="text-xs qz-text-muted">
                                      {dateLabel}
                                    </span>
                                  </div>
                                  <h3 className="mt-1 font-display text-sm sm:text-base font-semibold qz-text truncate">
                                    {quiz.title}
                                  </h3>
                                  <p className="mt-0.5 text-xs qz-text-muted font-mono-tabular">
                                    {quiz.questions.length} Qs ·{' '}
                                    {quiz.timeLimitMinutes > 0
                                      ? `${quiz.timeLimitMinutes}m`
                                      : 'Untimed'}
                                    {participation && (
                                      <>
                                        {' '}
                                        · {participation.count} entries (
                                        {participation.avgPct}%)
                                      </>
                                    )}
                                  </p>
                                </div>
                              </div>

                              <Button
                                variant="secondary"
                                size="sm"
                                onClick={async () => {
                                  const ok = await copyTextSafely(quiz.joinCode);
                                  if (ok) onNotify(`Copied ${quiz.joinCode}`);
                                }}
                                className="font-mono-tabular shrink-0"
                              >
                                <span className="qz-accent-text">{quiz.joinCode}</span>
                                <Copy className="h-3.5 w-3.5 qz-text-muted" />
                              </Button>
                            </div>

                            <div className="pt-3 border-t qz-border flex items-center justify-between gap-1.5 flex-wrap">
                              <div className="flex items-center gap-1.5 flex-wrap">
                                <Button
                                  variant="secondary"
                                  size="sm"
                                  onClick={() => handleOpenEdit(quiz)}
                                >
                                  <Edit3 className="h-3.5 w-3.5" />
                                  <span>Edit</span>
                                </Button>
                                <Button
                                  variant="secondary"
                                  size="sm"
                                  onClick={() => setPreviewQuiz(quiz)}
                                >
                                  <Eye className="h-3.5 w-3.5" />
                                  <span>Preview</span>
                                </Button>
                                <Button
                                  variant="secondary"
                                  size="sm"
                                  onClick={() => {
                                    setAnalyticsQuizId(quiz.id);
                                    setActiveTab('analytics');
                                  }}
                                >
                                  <BarChart3 className="h-3.5 w-3.5" />
                                  <span>Analytics</span>
                                </Button>
                              </div>

                              <div className="flex items-center gap-1">
                                {quiz.isPublished && (
                                  <Button
                                    variant="outline"
                                    size="icon"
                                    onClick={() => setShareQuiz(quiz)}
                                    aria-label="Share join code"
                                  >
                                    <Share2 className="h-4 w-4" />
                                  </Button>
                                )}
                                <Button
                                  variant="ghost"
                                  size="icon"
                                  onClick={() => setQuizToDelete(quiz)}
                                  aria-label="Delete quiz"
                                  className="text-[var(--qz-danger)] hover:bg-[var(--qz-danger-soft)]"
                                >
                                  <Trash2 className="h-4 w-4" />
                                </Button>
                              </div>
                            </div>
                          </article>
                        );
                      })}
                    </div>
                  )}
                </div>

                {/* Right 4 Cols: Quiz Sessions + Recent Participation */}
                <aside className="lg:col-span-4 space-y-4">
                  {/* Live Quiz Sessions (Published Join Codes) */}
                  <section className="rounded-2xl qz-card p-4 sm:p-5 space-y-3">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <Radio className="h-4 w-4 qz-accent-text" />
                        <h3 className="font-display text-sm font-semibold qz-text">
                          Quiz Sessions
                        </h3>
                      </div>
                      <Badge tone="accent" className="font-mono-tabular">
                        {stats.published} live
                      </Badge>
                    </div>

                    {liveSessions.length === 0 ? (
                      <p className="text-xs qz-text-muted">
                        Publish a quiz to generate an active 6-character join
                        code.
                      </p>
                    ) : (
                      <div className="space-y-2">
                        {liveSessions.map((q) => (
                          <div
                            key={q.id}
                            className="rounded-xl qz-well border qz-border px-3 py-2.5 flex items-center justify-between gap-2"
                          >
                            <div className="min-w-0">
                              <p className="text-xs font-semibold qz-text truncate">
                                {q.title}
                              </p>
                              <p className="text-[11px] font-mono-tabular qz-accent-text">
                                {q.joinCode}
                              </p>
                            </div>
                            <Button
                              variant="secondary"
                              size="icon"
                              onClick={() => setShareQuiz(q)}
                              aria-label={`Share ${q.title}`}
                            >
                              <Share2 className="h-3.5 w-3.5" />
                            </Button>
                          </div>
                        ))}
                      </div>
                    )}
                  </section>

                  {/* Recent Participation */}
                  <section className="rounded-2xl qz-card p-4 sm:p-5 space-y-3">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <Activity className="h-4 w-4 qz-accent-text" />
                        <h3 className="font-display text-sm font-semibold qz-text">
                          Recent Submissions
                        </h3>
                      </div>
                      <span className="text-xs font-mono-tabular qz-text-muted flex items-center gap-1">
                        <Users className="h-3 w-3" />
                        {stats.uniqueStudents}
                      </span>
                    </div>

                    {recentActivity.length === 0 ? (
                      <p className="text-xs qz-text-muted">
                        Student submissions will appear here once attempts are
                        completed.
                      </p>
                    ) : (
                      <div className="qz-divide">
                        {recentActivity.map((att) => (
                          <button
                            key={att.id}
                            type="button"
                            onClick={() => {
                              setAnalyticsQuizId(att.quizId);
                              setActiveTab('analytics');
                            }}
                            className="w-full py-2.5 first:pt-0 last:pb-0 flex items-center justify-between gap-2 text-left cursor-pointer group"
                          >
                            <div className="min-w-0">
                              <p className="text-xs font-semibold qz-text truncate group-hover:text-[var(--qz-accent)] transition-colors">
                                {att.studentName}
                              </p>
                              <p className="text-[11px] qz-text-muted truncate">
                                {att.quizTitle}
                              </p>
                            </div>
                            <Badge
                              tone={att.percentage >= 70 ? 'success' : 'danger'}
                              className="font-mono-tabular shrink-0"
                            >
                              {att.percentage}%
                            </Badge>
                          </button>
                        ))}
                      </div>
                    )}
                  </section>
                </aside>
              </div>
            </>
          )}
        </div>
      )}

      {/* CREATE QUIZ / EDITOR */}
      {activeTab === 'create' &&
        (editingDraft ? (
          <QuizEditor
            initialDraft={editingDraft}
            saving={savingQuiz}
            onCancel={() => {
              setEditingDraft(null);
              if (editingDraft.id) setActiveTab('quizzes');
            }}
            onSave={handleSaveQuiz}
            onNotify={onNotify}
          />
        ) : (
          <QuizGenerator onGenerated={(draft) => setEditingDraft(draft)} />
        ))}

      {/* ANALYTICS */}
      {activeTab === 'analytics' && (
        <div className="space-y-4">
          {quizzes.length === 0 ? (
            <EmptyState
              illustration="analytics"
              title="No analytics yet"
              description="Create and publish a quiz first to review class analytics."
              actionLabel="Create Quiz"
              onAction={() => {
                setEditingDraft(null);
                setActiveTab('create');
              }}
            />
          ) : (
            <>
              {quizzes.length > 1 && (
                <select
                  aria-label="Select Quiz"
                  value={selectedAnalyticsQuiz?.id || ''}
                  onChange={(e) => setAnalyticsQuizId(e.target.value)}
                  className="w-full max-w-md min-h-[44px] rounded-full qz-input px-4 text-sm font-medium"
                >
                  {quizzes.map((q) => (
                    <option key={q.id} value={q.id}>
                      {q.title} ({q.joinCode})
                    </option>
                  ))}
                </select>
              )}

              {selectedAnalyticsQuiz && (
                <QuizAnalytics
                  teacherId={profile.uid}
                  quiz={selectedAnalyticsQuiz}
                  onNotify={onNotify}
                />
              )}
            </>
          )}
        </div>
      )}

      {/* SETTINGS */}
      {activeTab === 'settings' && (
        <SettingsView
          themePreference={themePreference}
          onChangeTheme={onChangeTheme}
          onNotify={onNotify}
        />
      )}

      {/* SHARE SHEET */}
      {shareQuiz && (
        <QuizShareSheet
          quiz={shareQuiz}
          onClose={() => setShareQuiz(null)}
          onNotify={onNotify}
        />
      )}

      {/* PREVIEW MODAL */}
      {previewQuiz && (
        <QuizPreviewModal
          open={Boolean(previewQuiz)}
          onClose={() => setPreviewQuiz(null)}
          title={previewQuiz.title}
          timeLimitMinutes={previewQuiz.timeLimitMinutes}
          questions={previewQuiz.questions}
        />
      )}

      {/* DELETE CONFIRMATION */}
      <ModalSheet
        open={Boolean(quizToDelete)}
        onClose={() => setQuizToDelete(null)}
        title="Delete Quiz?"
        maxWidthClass="max-w-sm"
      >
        {quizToDelete && (
          <>
            <p className="text-sm qz-text-secondary">
              Remove &ldquo;{quizToDelete.title}&rdquo; ({quizToDelete.joinCode})?
            </p>
            <div className="mt-5 grid grid-cols-2 gap-2.5">
              <Button
                variant="secondary"
                size="md"
                onClick={() => setQuizToDelete(null)}
              >
                Cancel
              </Button>
              <Button
                variant="danger"
                size="md"
                loading={deleting}
                onClick={() => void handleConfirmDelete()}
              >
                Delete
              </Button>
            </div>
          </>
        )}
      </ModalSheet>
    </AppShell>
  );
};
