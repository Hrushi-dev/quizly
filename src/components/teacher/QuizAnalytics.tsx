import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  Calendar,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Download,
  XCircle,
} from 'lucide-react';
import { downloadQuizAnalyticsCsv } from '../../lib/api';
import {
  listQuizAttemptsForTeacher,
  timestampToMillis,
} from '../../lib/firestoreService';
import type { QuizAttemptDocument, QuizDocument } from '../../types/quiz';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { EmptyState } from '../ui/EmptyState';
import { ScoreRing } from '../ui/ScoreRing';
import { DashboardSkeleton } from '../ui/Skeleton';

interface QuizAnalyticsProps {
  teacherId: string;
  quiz: QuizDocument;
  onBack?: () => void;
  onNotify: (message: string) => void;
}

export const QuizAnalytics: React.FC<QuizAnalyticsProps> = ({
  teacherId,
  quiz,
  onBack,
  onNotify,
}) => {
  const [attempts, setAttempts] = useState<QuizAttemptDocument[]>([]);
  const [loading, setLoading] = useState(true);
  const [expandedAttemptId, setExpandedAttemptId] = useState<string | null>(
    null
  );

  useEffect(() => {
    let active = true;
    setLoading(true);
    listQuizAttemptsForTeacher(teacherId, quiz.id)
      .then((rows) => {
        if (active) setAttempts(rows);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [teacherId, quiz.id]);

  const metrics = useMemo(() => {
    if (attempts.length === 0) {
      return {
        averagePct: 0,
        highestPct: 0,
        lowestPct: 0,
        uniqueStudents: 0,
        avgDurationSec: 0,
        bands: [
          { label: '85–100%', count: 0, color: 'bg-[var(--qz-success)]' },
          { label: '70–84%', count: 0, color: 'bg-[var(--qz-accent)]' },
          { label: '50–69%', count: 0, color: 'bg-[var(--qz-warning)]' },
          { label: '0–49%', count: 0, color: 'bg-[var(--qz-danger)]' },
        ],
        missedQuestions: [] as Array<{
          questionId: string;
          index: number;
          prompt: string;
          correctAnswer: string;
          missedCount: number;
          totalCount: number;
          missRate: number;
        }>,
        dailyTrend: [] as Array<{
          dateKey: string;
          label: string;
          count: number;
          avgPct: number;
        }>,
      };
    }

    const avgPct = Math.round(
      attempts.reduce((sum, a) => sum + a.percentage, 0) / attempts.length
    );
    const highestPct = Math.max(...attempts.map((a) => a.percentage));
    const lowestPct = Math.min(...attempts.map((a) => a.percentage));
    const uniqueStudents = new Set(attempts.map((a) => a.studentId)).size;
    const avgDurationSec = Math.round(
      attempts.reduce((sum, a) => sum + a.durationSeconds, 0) / attempts.length
    );

    const bands = [
      {
        label: '85–100%',
        count: attempts.filter((a) => a.percentage >= 85).length,
        color: 'bg-[var(--qz-success)]',
      },
      {
        label: '70–84%',
        count: attempts.filter((a) => a.percentage >= 70 && a.percentage < 85)
          .length,
        color: 'bg-[var(--qz-accent)]',
      },
      {
        label: '50–69%',
        count: attempts.filter((a) => a.percentage >= 50 && a.percentage < 70)
          .length,
        color: 'bg-[var(--qz-warning)]',
      },
      {
        label: '0–49%',
        count: attempts.filter((a) => a.percentage < 50).length,
        color: 'bg-[var(--qz-danger)]',
      },
    ];

    const missedQuestions = quiz.questions
      .map((q, idx) => {
        let total = 0;
        let missed = 0;
        for (const attempt of attempts) {
          const rec = attempt.answers.find((a) => a.questionId === q.id);
          if (rec) {
            total += 1;
            if (!rec.isCorrect) missed += 1;
          }
        }
        return {
          questionId: q.id,
          index: idx + 1,
          prompt: q.prompt,
          correctAnswer: q.correctAnswer,
          missedCount: missed,
          totalCount: total,
          missRate: total > 0 ? Math.round((missed / total) * 100) : 0,
        };
      })
      .filter((item) => item.totalCount > 0)
      .sort((a, b) => b.missRate - a.missRate || b.missedCount - a.missedCount);

    // Real time-based comparison grouped by submission calendar day
    const dayMap = new Map<string, { label: string; scores: number[]; ts: number }>();
    for (const att of attempts) {
      const ms = timestampToMillis(att.submittedAt);
      if (!ms) continue;
      const d = new Date(ms);
      const dateKey = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
      const label = d.toLocaleDateString(undefined, {
        month: 'short',
        day: 'numeric',
      });
      const entry = dayMap.get(dateKey) || { label, scores: [], ts: ms };
      entry.scores.push(att.percentage);
      dayMap.set(dateKey, entry);
    }

    const dailyTrend = Array.from(dayMap.entries())
      .sort(([a], [b]) => a.localeCompare(b))
      .slice(-7)
      .map(([dateKey, info]) => ({
        dateKey,
        label: info.label,
        count: info.scores.length,
        avgPct: Math.round(
          info.scores.reduce((s, v) => s + v, 0) / info.scores.length
        ),
      }));

    return {
      averagePct: avgPct,
      highestPct,
      lowestPct,
      uniqueStudents,
      avgDurationSec,
      bands,
      missedQuestions,
      dailyTrend,
    };
  }, [attempts, quiz.questions]);

  const formatDuration = (sec: number) => {
    const mins = Math.floor(sec / 60);
    const rem = sec % 60;
    return `${mins}m ${rem}s`;
  };

  const formatDate = (ts: unknown) => {
    const ms = timestampToMillis(ts);
    if (!ms) return 'Just now';
    return new Date(ms).toLocaleString(undefined, {
      month: 'short',
      day: 'numeric',
      hour: 'numeric',
      minute: '2-digit',
    });
  };

  const handleExportCsv = () => {
    if (attempts.length === 0) {
      onNotify('No submissions to export yet.');
      return;
    }
    downloadQuizAnalyticsCsv(quiz, attempts);
    onNotify('Analytics CSV downloaded.');
  };

  return (
    <div className="space-y-5">
      {/* Header Row */}
      <div className="flex flex-wrap items-center justify-between gap-3 pb-4 border-b qz-border">
        <div className="min-w-0 space-y-1">
          {onBack && (
            <Button variant="secondary" size="sm" onClick={onBack} className="mb-1">
              <ArrowLeft className="h-4 w-4" />
              <span>All Quizzes</span>
            </Button>
          )}
          <h2 className="font-display text-xl sm:text-2xl font-bold qz-text truncate">
            {quiz.title}
          </h2>
          <div className="flex items-center gap-2 flex-wrap text-xs qz-text-muted">
            <Badge tone="accent" className="font-mono-tabular">
              {quiz.joinCode}
            </Badge>
            <span>{quiz.questions.length} questions</span>
            <span>·</span>
            <span className="capitalize">{quiz.difficulty}</span>
          </div>
        </div>

        <Button
          variant="primary"
          size="md"
          onClick={handleExportCsv}
          disabled={attempts.length === 0}
        >
          <Download className="h-4 w-4" />
          <span>Export CSV</span>
        </Button>
      </div>

      {loading ? (
        <DashboardSkeleton />
      ) : attempts.length === 0 ? (
        <EmptyState
          illustration="analytics"
          title="No student submissions yet"
          description={`Share join code ${quiz.joinCode} with your class. Class averages, score distributions, and question-level insights will appear here once students submit.`}
        />
      ) : (
        <>
          {/* Class Performance Overview + Score Distribution */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
            <section className="lg:col-span-7 rounded-xl qz-card p-5 sm:p-6 flex flex-col sm:flex-row items-center gap-6">
              <ScoreRing
                percentage={metrics.averagePct}
                size={120}
                strokeWidth={8}
                label="Class Avg"
              />
              <div className="flex-1 w-full grid grid-cols-2 gap-3">
                <div className="rounded-lg qz-well border qz-border p-3">
                  <p className="text-xs qz-text-secondary">Submissions</p>
                  <p className="mt-1 font-mono-tabular text-xl font-bold qz-text">
                    {attempts.length}
                    <span className="text-xs font-normal qz-text-muted ml-1.5">
                      ({metrics.uniqueStudents}{' '}
                      {metrics.uniqueStudents === 1 ? 'student' : 'students'})
                    </span>
                  </p>
                </div>
                <div className="rounded-lg qz-well border qz-border p-3">
                  <p className="text-xs qz-text-secondary">Avg Duration</p>
                  <p className="mt-1 font-mono-tabular text-xl font-bold qz-text">
                    {formatDuration(metrics.avgDurationSec)}
                  </p>
                </div>
                <div className="rounded-lg qz-well border qz-border p-3">
                  <p className="text-xs qz-text-secondary">Highest Score</p>
                  <p className="mt-1 font-mono-tabular text-xl font-bold text-[var(--qz-success)]">
                    {metrics.highestPct}%
                  </p>
                </div>
                <div className="rounded-lg qz-well border qz-border p-3">
                  <p className="text-xs qz-text-secondary">Lowest Score</p>
                  <p className="mt-1 font-mono-tabular text-xl font-bold qz-text-secondary">
                    {metrics.lowestPct}%
                  </p>
                </div>
              </div>
            </section>

            {/* Score Distribution Card */}
            <section className="lg:col-span-5 rounded-xl qz-card p-5 sm:p-6 flex flex-col justify-center">
              <h3 className="font-display text-sm font-semibold qz-text">
                Score Distribution
              </h3>
              <div className="mt-4 space-y-3">
                {metrics.bands.map((band) => {
                  const pct = Math.round((band.count / attempts.length) * 100);
                  return (
                    <div
                      key={band.label}
                      className="flex items-center gap-3 text-xs"
                    >
                      <span className="font-mono-tabular w-16 qz-text-secondary shrink-0">
                        {band.label}
                      </span>
                      <div className="flex-1 h-2 rounded-full bg-[var(--qz-track)] overflow-hidden">
                        <div
                          className={`h-full rounded-full ${band.color} transition-all duration-300`}
                          style={{
                            width: `${band.count > 0 ? Math.max(6, pct) : 0}%`,
                          }}
                        />
                      </div>
                      <span className="font-mono-tabular w-7 text-right font-semibold qz-text">
                        {band.count}
                      </span>
                    </div>
                  );
                })}
              </div>
            </section>
          </div>

          {/* Real Time-Based Comparison (shown only when >= 2 days of real submissions exist) */}
          {metrics.dailyTrend.length >= 2 && (
            <section className="rounded-xl qz-card p-5 sm:p-6">
              <div className="flex items-center justify-between gap-3">
                <div className="flex items-center gap-2">
                  <Calendar className="h-4 w-4 qz-accent-text" />
                  <h3 className="font-display text-sm font-semibold qz-text">
                    Performance Over Time
                  </h3>
                </div>
                <span className="text-xs qz-text-muted">
                  Daily class average across {metrics.dailyTrend.length} active days
                </span>
              </div>

              <div className="mt-5 grid grid-cols-2 sm:grid-cols-4 md:grid-cols-7 gap-3 items-end">
                {metrics.dailyTrend.map((day) => (
                  <div
                    key={day.dateKey}
                    className="rounded-lg qz-well border qz-border p-3 flex flex-col items-center gap-2"
                  >
                    <span className="font-mono-tabular text-xs font-semibold qz-text">
                      {day.avgPct}%
                    </span>
                    <div className="w-full h-16 rounded-md bg-[var(--qz-track)] flex items-end overflow-hidden p-0.5">
                      <div
                        className="w-full rounded-sm bg-[var(--qz-accent)]"
                        style={{ height: `${Math.max(10, day.avgPct)}%` }}
                      />
                    </div>
                    <div className="text-center">
                      <p className="text-[11px] font-medium qz-text-secondary">
                        {day.label}
                      </p>
                      <p className="text-[10px] qz-text-muted font-mono-tabular">
                        {day.count} {day.count === 1 ? 'entry' : 'entries'}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}

          {/* Question-Level Insights */}
          <section className="rounded-xl qz-card p-5 sm:p-6">
            <h3 className="font-display text-base font-semibold qz-text">
              Question-Level Insights
            </h3>
            <p className="text-xs qz-text-secondary mt-0.5">
              Questions ranked by miss rate to highlight topics for review.
            </p>

            <div className="mt-4 qz-divide">
              {metrics.missedQuestions.slice(0, 8).map((item) => (
                <div
                  key={item.questionId}
                  className="py-3.5 first:pt-0 last:pb-0"
                >
                  <div className="flex items-start justify-between gap-4">
                    <p className="text-sm font-medium leading-snug qz-text">
                      <span className="font-mono-tabular qz-text-muted mr-1.5">
                        Q{item.index}.
                      </span>
                      {item.prompt}
                    </p>
                    <Badge
                      tone={
                        item.missRate >= 50
                          ? 'danger'
                          : item.missRate > 0
                            ? 'warning'
                            : 'success'
                      }
                      className="font-mono-tabular shrink-0"
                    >
                      {item.missRate}% missed
                    </Badge>
                  </div>
                  <div className="mt-2 h-1.5 w-full rounded-full bg-[var(--qz-track)] overflow-hidden">
                    <div
                      className={`h-full rounded-full ${
                        item.missRate >= 50
                          ? 'bg-[var(--qz-danger)]'
                          : item.missRate > 0
                            ? 'bg-[var(--qz-warning)]'
                            : 'bg-[var(--qz-success)]'
                      }`}
                      style={{ width: `${Math.max(4, item.missRate)}%` }}
                    />
                  </div>
                  <p className="mt-1.5 text-xs qz-text-muted">
                    {item.missedCount} of {item.totalCount} missed · Correct:{' '}
                    <span className="qz-text font-medium">
                      {item.correctAnswer}
                    </span>
                  </p>
                </div>
              ))}
            </div>
          </section>

          {/* Individual Student Performance */}
          <section className="rounded-xl qz-card p-5 sm:p-6">
            <h3 className="font-display text-base font-semibold qz-text">
              Student Submissions
            </h3>
            <p className="text-xs qz-text-secondary mt-0.5">
              Expand any row to review individual answers and AI grading notes.
            </p>

            <div className="mt-4 space-y-2">
              {attempts.map((attempt) => {
                const expanded = expandedAttemptId === attempt.id;
                return (
                  <div
                    key={attempt.id}
                    className="rounded-lg border qz-border overflow-hidden"
                  >
                    <button
                      type="button"
                      onClick={() =>
                        setExpandedAttemptId(expanded ? null : attempt.id)
                      }
                      className="w-full min-h-[56px] px-4 py-2.5 flex items-center justify-between gap-3 text-left hover:bg-[var(--qz-surface-elevated)]/60 transition-colors cursor-pointer"
                    >
                      <div className="min-w-0">
                        <p className="text-sm font-medium qz-text truncate">
                          {attempt.studentName}
                        </p>
                        <p className="text-xs qz-text-muted truncate">
                          {attempt.studentEmail} · {formatDate(attempt.submittedAt)} ·{' '}
                          {formatDuration(attempt.durationSeconds)}
                        </p>
                      </div>

                      <div className="flex items-center gap-3 shrink-0">
                        <div className="text-right font-mono-tabular">
                          <div
                            className={`text-sm font-bold ${
                              attempt.percentage >= 70
                                ? 'text-[var(--qz-success)]'
                                : 'text-[var(--qz-danger)]'
                            }`}
                          >
                            {attempt.percentage}%
                          </div>
                          <div className="text-xs qz-text-muted">
                            {attempt.score}/{attempt.totalQuestions}
                          </div>
                        </div>
                        <span className="h-7 w-7 rounded-md qz-well border qz-border flex items-center justify-center qz-text-muted">
                          {expanded ? (
                            <ChevronUp className="h-3.5 w-3.5" />
                          ) : (
                            <ChevronDown className="h-3.5 w-3.5" />
                          )}
                        </span>
                      </div>
                    </button>

                    {expanded && (
                      <div className="px-4 pb-4 pt-3 border-t qz-border bg-[var(--qz-bg-secondary)] space-y-2">
                        {attempt.answers.map((ans, idx) => (
                          <div
                            key={`${attempt.id}_${ans.questionId}_${idx}`}
                            className="rounded-lg bg-[var(--qz-surface)] border qz-border p-3 text-xs space-y-1.5"
                          >
                            <div className="flex items-start justify-between gap-2">
                              <p className="font-medium leading-snug qz-text text-sm">
                                <span className="font-mono-tabular text-xs qz-text-muted mr-1.5">
                                  Q{idx + 1}.
                                </span>
                                {ans.prompt}
                              </p>
                              {ans.isCorrect ? (
                                <Badge tone="success" className="shrink-0">
                                  <CheckCircle2 className="h-3 w-3" />
                                  Correct
                                </Badge>
                              ) : (
                                <Badge tone="danger" className="shrink-0">
                                  <XCircle className="h-3 w-3" />
                                  Missed
                                </Badge>
                              )}
                            </div>
                            <p className="qz-text-muted">
                              Student answer:{' '}
                              <span className="qz-text font-medium">
                                {ans.studentAnswer || '(Blank)'}
                              </span>
                            </p>
                            {!ans.isCorrect && (
                              <p className="qz-text-muted">
                                Correct answer:{' '}
                                <span className="qz-text font-medium">
                                  {ans.correctAnswer}
                                </span>
                              </p>
                            )}
                            {ans.aiFeedback && (
                              <p className="qz-accent-text font-medium">
                                AI Grading Note: {ans.aiFeedback}
                              </p>
                            )}
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </section>
        </>
      )}
    </div>
  );
};
