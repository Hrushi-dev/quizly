import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  Clock,
  Sparkles,
  XCircle,
} from 'lucide-react';
import { timestampToMillis } from '../../lib/firestoreService';
import type { QuizAttemptDocument } from '../../types/quiz';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { ScoreRing } from '../ui/ScoreRing';

interface QuizResultsProps {
  attempt: QuizAttemptDocument;
  onBack: () => void;
  backLabel?: string;
}

export const QuizResults: React.FC<QuizResultsProps> = ({
  attempt,
  onBack,
  backLabel = 'Back to Dashboard',
}) => {
  const [filter, setFilter] = useState<'all' | 'missed' | 'correct'>('all');

  const wrongCount = Math.max(0, attempt.totalQuestions - attempt.score);
  const mins = Math.floor(attempt.durationSeconds / 60);
  const secs = attempt.durationSeconds % 60;
  const submittedMs = timestampToMillis(attempt.submittedAt);

  const performanceTitle =
    attempt.percentage >= 90
      ? 'Excellent Mastery'
      : attempt.percentage >= 75
        ? 'Strong Performance'
        : attempt.percentage >= 50
          ? 'Solid Progress'
          : 'Needs Review';

  const filteredAnswers = useMemo(() => {
    return attempt.answers
      .map((item, idx) => ({ item, idx }))
      .filter(({ item }) => {
        if (filter === 'missed') return !item.isCorrect;
        if (filter === 'correct') return item.isCorrect;
        return true;
      });
  }, [attempt.answers, filter]);

  return (
    <div className="space-y-5 max-w-3xl mx-auto">
      <Button variant="secondary" size="sm" onClick={onBack}>
        <ArrowLeft className="h-4 w-4" />
        <span>{backLabel}</span>
      </Button>

      {/* Score Summary Card */}
      <section className="rounded-xl qz-card p-5 sm:p-6 flex flex-col sm:flex-row items-center gap-6">
        <ScoreRing
          percentage={attempt.percentage}
          size={124}
          strokeWidth={8}
          label={`${attempt.score}/${attempt.totalQuestions}`}
        />

        <div className="flex-1 w-full text-center sm:text-left">
          <div className="flex items-center justify-center sm:justify-start gap-2 flex-wrap">
            <Badge tone="accent">{performanceTitle}</Badge>
            <span className="text-xs font-mono-tabular qz-text-muted">
              Code {attempt.joinCode}
              {submittedMs
                ? ` · ${new Date(submittedMs).toLocaleDateString(undefined, {
                    month: 'short',
                    day: 'numeric',
                  })}`
                : ''}
            </span>
          </div>

          <h2 className="mt-2 font-display text-xl sm:text-2xl font-bold leading-tight qz-text">
            {attempt.quizTitle}
          </h2>

          <div className="mt-4 grid grid-cols-3 gap-2.5 pt-4 border-t qz-border">
            <div className="rounded-lg qz-well border qz-border p-3">
              <p className="text-xs qz-text-secondary">Correct</p>
              <p className="mt-1 font-mono-tabular text-lg font-bold text-[var(--qz-success)]">
                {attempt.score}
              </p>
            </div>
            <div className="rounded-lg qz-well border qz-border p-3">
              <p className="text-xs qz-text-secondary">Incorrect</p>
              <p className="mt-1 font-mono-tabular text-lg font-bold text-[var(--qz-danger)]">
                {wrongCount}
              </p>
            </div>
            <div className="rounded-lg qz-well border qz-border p-3">
              <p className="text-xs qz-text-secondary">Time</p>
              <p className="mt-1 font-mono-tabular text-lg font-bold qz-text inline-flex items-center justify-center sm:justify-start gap-1">
                <Clock className="h-3.5 w-3.5 qz-text-muted hidden sm:inline" />
                <span>
                  {mins}:{String(secs).padStart(2, '0')}
                </span>
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Filter Bar + Detailed Review */}
      <div className="space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <h3 className="font-display text-base font-semibold qz-text">
            Question Review &amp; AI Explanations
          </h3>

          <div
            role="tablist"
            aria-label="Filter question review"
            className="grid grid-cols-3 p-1 rounded-lg qz-segmented sm:w-72"
          >
            {(
              [
                { id: 'all', label: `All (${attempt.totalQuestions})` },
                { id: 'missed', label: `Missed (${wrongCount})` },
                { id: 'correct', label: `Correct (${attempt.score})` },
              ] as const
            ).map((tab) => (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={filter === tab.id}
                onClick={() => setFilter(tab.id)}
                className={`min-h-[34px] rounded-md text-xs font-medium transition-colors whitespace-nowrap px-2 cursor-pointer ${
                  filter === tab.id
                    ? 'qz-segmented-active'
                    : 'qz-text-secondary hover:qz-text'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        {filteredAnswers.length === 0 ? (
          <div className="rounded-xl qz-card p-8 text-center text-sm qz-text-secondary">
            {filter === 'missed'
              ? 'Perfect score — no missed questions to review.'
              : 'No matching questions in this filter.'}
          </div>
        ) : (
          filteredAnswers.map(({ item, idx }) => (
            <article
              key={`${item.questionId}_${idx}`}
              className="rounded-xl qz-card p-5 space-y-3.5"
            >
              <div className="flex items-start justify-between gap-3">
                <p className="font-display text-sm sm:text-base font-semibold leading-snug qz-text">
                  <span className="font-mono-tabular text-xs qz-text-muted mr-1.5">
                    Q{idx + 1}.
                  </span>
                  {item.prompt}
                </p>

                {item.isCorrect ? (
                  <Badge tone="success" className="shrink-0">
                    <CheckCircle2 className="h-3.5 w-3.5" />
                    <span>Correct</span>
                  </Badge>
                ) : (
                  <Badge tone="danger" className="shrink-0">
                    <XCircle className="h-3.5 w-3.5" />
                    <span>Incorrect</span>
                  </Badge>
                )}
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 text-sm">
                <div className="rounded-lg qz-well border qz-border px-3.5 py-2.5">
                  <span className="block text-xs qz-text-muted">Your Answer</span>
                  <p
                    className={`mt-0.5 font-medium ${
                      item.isCorrect
                        ? 'text-[var(--qz-success)]'
                        : 'text-[var(--qz-danger)]'
                    }`}
                  >
                    {item.studentAnswer || '(No answer submitted)'}
                  </p>
                </div>

                <div className="rounded-lg qz-well border qz-border px-3.5 py-2.5">
                  <span className="block text-xs qz-text-muted">
                    Correct Answer
                  </span>
                  <p className="mt-0.5 font-medium qz-text">
                    {item.correctAnswer}
                  </p>
                </div>
              </div>

              {item.aiFeedback && (
                <div className="rounded-lg bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] px-3.5 py-2.5 text-xs">
                  <span className="inline-flex items-center gap-1.5 font-semibold qz-accent-text">
                    <Sparkles className="h-3.5 w-3.5" />
                    AI Grading Feedback
                  </span>
                  <p className="mt-1 text-sm qz-text leading-relaxed">
                    {item.aiFeedback}
                  </p>
                </div>
              )}

              {item.explanation && (
                <div className="pt-2.5 border-t qz-border text-xs sm:text-sm qz-text-secondary leading-relaxed">
                  <span className="font-semibold qz-text">Explanation: </span>
                  {item.explanation}
                </div>
              )}
            </article>
          ))
        )}
      </div>
    </div>
  );
};
