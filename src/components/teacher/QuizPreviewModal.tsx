import React, { useState } from 'react';
import {
  Check,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Eye,
  Sparkles,
  XCircle,
} from 'lucide-react';
import type { QuizQuestion } from '../../types/quiz';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { ModalSheet } from '../ui/ModalSheet';

interface QuizPreviewModalProps {
  open: boolean;
  onClose: () => void;
  title: string;
  timeLimitMinutes: number;
  questions: QuizQuestion[];
}

export const QuizPreviewModal: React.FC<QuizPreviewModalProps> = ({
  open,
  onClose,
  title,
  timeLimitMinutes,
  questions,
}) => {
  const [index, setIndex] = useState(0);
  const [selectedAnswers, setSelectedAnswers] = useState<Record<string, string>>({});

  if (!open || questions.length === 0) return null;

  const safeIdx = Math.min(index, questions.length - 1);
  const q = questions[safeIdx];
  const chosen = selectedAnswers[q.id] ?? null;

  const handleClose = () => {
    setIndex(0);
    setSelectedAnswers({});
    onClose();
  };

  return (
    <ModalSheet
      open={open}
      onClose={handleClose}
      title="Quiz Preview"
      subtitle={title || 'Untitled Quiz'}
      maxWidthClass="max-w-2xl"
    >
      <div className="space-y-4">
        {/* Top Meta Bar */}
        <div className="flex items-center justify-between gap-3 rounded-lg qz-well border qz-border px-3.5 py-2.5">
          <div className="flex items-center gap-2">
            <Eye className="h-3.5 w-3.5 qz-accent-text" />
            <span className="font-mono-tabular text-xs font-semibold qz-text">
              Question {safeIdx + 1} of {questions.length}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <Badge tone="neutral">
              {q.type === 'mcq'
                ? 'Multiple Choice'
                : q.type === 'true_false'
                  ? 'True / False'
                  : 'Short Answer'}
            </Badge>
            <span className="inline-flex items-center gap-1 font-mono-tabular text-xs qz-text-secondary">
              <Clock className="h-3.5 w-3.5 qz-accent-text" />
              {timeLimitMinutes > 0 ? `${timeLimitMinutes}m` : 'Untimed'}
            </span>
          </div>
        </div>

        {/* Progress Bar */}
        <div className="h-1 w-full rounded-full bg-[var(--qz-track)] overflow-hidden">
          <div
            className="h-full bg-[var(--qz-accent)] transition-all duration-200"
            style={{ width: `${((safeIdx + 1) / questions.length) * 100}%` }}
          />
        </div>

        {/* Question Card */}
        <div className="rounded-xl border qz-border bg-[var(--qz-bg-secondary)] p-5 space-y-4">
          <p className="font-display text-base sm:text-lg font-semibold leading-snug qz-text">
            {q.prompt || '(No prompt entered yet)'}
          </p>

          {q.type === 'mcq' && (
            <div className="space-y-2">
              {q.options.map((opt, i) => {
                const isSelected = chosen === opt;
                const isCorrect = opt.trim() === q.correctAnswer.trim();
                const showFeedback = chosen !== null;

                let cls =
                  'qz-border bg-[var(--qz-surface)] hover:border-[var(--qz-border-strong)]';
                if (showFeedback && isCorrect) {
                  cls = 'border-[var(--qz-success)] bg-[var(--qz-success-soft)]';
                } else if (showFeedback && isSelected && !isCorrect) {
                  cls = 'border-[var(--qz-danger)] bg-[var(--qz-danger-soft)]';
                }

                return (
                  <button
                    key={`${q.id}_${i}`}
                    type="button"
                    onClick={() =>
                      setSelectedAnswers((prev) => ({ ...prev, [q.id]: opt }))
                    }
                    className={`w-full min-h-[44px] rounded-lg px-3.5 py-2.5 border text-left flex items-center justify-between gap-3 transition-colors cursor-pointer ${cls}`}
                  >
                    <span className="flex items-center gap-2.5 text-sm qz-text">
                      <span className="h-6 w-6 rounded-md qz-well border qz-border font-mono-tabular text-xs font-semibold qz-text-secondary flex items-center justify-center shrink-0">
                        {String.fromCharCode(65 + i)}
                      </span>
                      <span>{opt}</span>
                    </span>
                    {showFeedback && isCorrect && (
                      <CheckCircle2 className="h-4 w-4 text-[var(--qz-success)] shrink-0" />
                    )}
                    {showFeedback && isSelected && !isCorrect && (
                      <XCircle className="h-4 w-4 text-[var(--qz-danger)] shrink-0" />
                    )}
                  </button>
                );
              })}
            </div>
          )}

          {q.type === 'true_false' && (
            <div className="grid grid-cols-2 gap-2.5">
              {['True', 'False'].map((choice) => {
                const isSelected = chosen === choice;
                const isCorrect = choice === q.correctAnswer;
                const showFeedback = chosen !== null;

                let cls =
                  'qz-border bg-[var(--qz-surface)] qz-text hover:border-[var(--qz-border-strong)]';
                if (showFeedback && isCorrect) {
                  cls =
                    'border-[var(--qz-success)] bg-[var(--qz-success-soft)] text-[var(--qz-success)]';
                } else if (showFeedback && isSelected && !isCorrect) {
                  cls =
                    'border-[var(--qz-danger)] bg-[var(--qz-danger-soft)] text-[var(--qz-danger)]';
                }

                return (
                  <button
                    key={choice}
                    type="button"
                    onClick={() =>
                      setSelectedAnswers((prev) => ({ ...prev, [q.id]: choice }))
                    }
                    className={`min-h-[52px] rounded-lg border font-medium text-sm flex items-center justify-center gap-2 transition-colors cursor-pointer ${cls}`}
                  >
                    {isSelected && <Check className="h-4 w-4" />}
                    <span>{choice}</span>
                  </button>
                );
              })}
            </div>
          )}

          {q.type === 'short_answer' && (
            <div className="rounded-lg border qz-border bg-[var(--qz-surface)] p-3.5 text-sm space-y-2">
              <p className="text-xs font-medium qz-text-muted">
                Students type a short written answer (AI semantically grades against the reference answer below):
              </p>
              <p className="font-medium qz-text">
                Model Answer: <span className="qz-accent-text">{q.correctAnswer || '(Not set)'}</span>
              </p>
            </div>
          )}

          {q.explanation && (
            <div className="pt-3 border-t qz-border flex items-start gap-2 text-xs qz-text-secondary">
              <Sparkles className="h-4 w-4 qz-accent-text shrink-0 mt-0.5" />
              <p>
                <span className="font-semibold qz-text">AI Explanation: </span>
                {q.explanation}
              </p>
            </div>
          )}
        </div>

        {/* Footer Controls */}
        <div className="flex items-center justify-between gap-2 pt-1">
          <Button
            variant="secondary"
            size="sm"
            disabled={safeIdx === 0}
            onClick={() => setIndex((i) => Math.max(0, i - 1))}
          >
            <ChevronLeft className="h-4 w-4" />
            <span>Previous</span>
          </Button>

          <Button
            variant="secondary"
            size="sm"
            disabled={safeIdx >= questions.length - 1}
            onClick={() => setIndex((i) => Math.min(questions.length - 1, i + 1))}
          >
            <span>Next</span>
            <ChevronRight className="h-4 w-4" />
          </Button>
        </div>
      </div>
    </ModalSheet>
  );
};
