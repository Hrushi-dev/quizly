import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { motion } from 'motion/react';
import {
  Check,
  ChevronLeft,
  ChevronRight,
  Clock,
  Grid,
  Send,
  X,
} from 'lucide-react';
import { gradeShortAnswersWithAI } from '../../lib/api';
import { submitQuizAttempt } from '../../lib/firestoreService';
import type {
  AttemptAnswerRecord,
  QuizAttemptDocument,
  QuizDocument,
  QuizQuestion,
  UserProfile,
} from '../../types/quiz';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { ModalSheet } from '../ui/ModalSheet';

interface QuizRunnerProps {
  quiz: QuizDocument;
  student: UserProfile;
  onExit: () => void;
  onComplete: (attempt: QuizAttemptDocument) => void;
}

function shuffleQuestions(list: QuizQuestion[]): QuizQuestion[] {
  const copy = [...list];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export const QuizRunner: React.FC<QuizRunnerProps> = ({
  quiz,
  student,
  onExit,
  onComplete,
}) => {
  const orderedQuestions = useMemo(
    () => (quiz.randomizeOrder ? shuffleQuestions(quiz.questions) : quiz.questions),
    [quiz]
  );

  const [currentIndex, setCurrentIndex] = useState(0);
  const [slideDir, setSlideDir] = useState<1 | -1>(1);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [showNavSheet, setShowNavSheet] = useState(false);
  const [showExitConfirm, setShowExitConfirm] = useState(false);
  const [showSubmitConfirm, setShowSubmitConfirm] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const startedAtRef = useRef<number>(Date.now());
  const submittedOnceRef = useRef<boolean>(false);

  const totalTimeSec =
    quiz.timeLimitMinutes > 0 ? quiz.timeLimitMinutes * 60 : null;
  const deadlineRef = useRef<number | null>(
    totalTimeSec ? Date.now() + totalTimeSec * 1000 : null
  );
  const [remainingSec, setRemainingSec] = useState<number | null>(totalTimeSec);

  const answersRef = useRef(answers);
  answersRef.current = answers;

  const goToIndex = (target: number) => {
    const clamped = Math.max(0, Math.min(orderedQuestions.length - 1, target));
    setSlideDir(clamped >= currentIndex ? 1 : -1);
    setCurrentIndex(clamped);
  };

  const handleFinalize = useCallback(async () => {
    if (submittedOnceRef.current) return;
    submittedOnceRef.current = true;
    setShowSubmitConfirm(false);
    setShowNavSheet(false);
    setSubmitting(true);
    setSubmitError(null);

    try {
      const currentAnswers = answersRef.current;
      const shortAnswerItems = orderedQuestions
        .filter((q) => q.type === 'short_answer')
        .map((q) => ({
          questionId: q.id,
          prompt: q.prompt,
          correctAnswer: q.correctAnswer,
          explanation: q.explanation,
          studentAnswer: (currentAnswers[q.id] || '').trim(),
        }));

      const aiGradeMap = new Map<string, { isCorrect: boolean; feedback: string }>();

      if (shortAnswerItems.length > 0) {
        const graded = await gradeShortAnswersWithAI(shortAnswerItems);
        for (const item of graded) {
          aiGradeMap.set(item.questionId, {
            isCorrect: item.isCorrect,
            feedback: item.feedback,
          });
        }
      }

      const records: AttemptAnswerRecord[] = orderedQuestions.map((q) => {
        const rawStudent = (currentAnswers[q.id] || '').trim();
        if (q.type === 'short_answer') {
          const graded = aiGradeMap.get(q.id);
          return {
            questionId: q.id,
            prompt: q.prompt,
            type: q.type,
            studentAnswer: rawStudent,
            correctAnswer: q.correctAnswer,
            isCorrect: Boolean(graded?.isCorrect),
            explanation: q.explanation,
            aiFeedback: graded?.feedback || '',
          };
        }

        const isCorrect =
          rawStudent.toLowerCase() === q.correctAnswer.trim().toLowerCase();
        return {
          questionId: q.id,
          prompt: q.prompt,
          type: q.type,
          studentAnswer: rawStudent,
          correctAnswer: q.correctAnswer,
          isCorrect,
          explanation: q.explanation,
          aiFeedback: '',
        };
      });

      const durationSeconds = Math.max(
        1,
        Math.round((Date.now() - startedAtRef.current) / 1000)
      );

      const savedAttempt = await submitQuizAttempt({
        quiz,
        student,
        answers: records,
        durationSeconds,
      });

      onComplete(savedAttempt);
    } catch (err) {
      submittedOnceRef.current = false;
      setSubmitting(false);
      setSubmitError(
        err instanceof Error
          ? err.message
          : 'Could not submit your quiz. Please check your connection and try again.'
      );
    }
  }, [orderedQuestions, quiz, student, onComplete]);

  useEffect(() => {
    if (!deadlineRef.current) return;
    const tick = () => {
      if (!deadlineRef.current) return;
      const secsLeft = Math.max(
        0,
        Math.ceil((deadlineRef.current - Date.now()) / 1000)
      );
      setRemainingSec(secsLeft);
      if (secsLeft <= 0 && !submittedOnceRef.current) {
        void handleFinalize();
      }
    };
    tick();
    const timer = window.setInterval(tick, 500);
    return () => window.clearInterval(timer);
  }, [handleFinalize]);

  const currentQuestion = orderedQuestions[currentIndex];
  const answeredCount = orderedQuestions.filter(
    (q) => (answers[q.id] || '').trim().length > 0
  ).length;
  const unansweredCount = orderedQuestions.length - answeredCount;
  const progressPct = Math.round(
    ((currentIndex + 1) / orderedQuestions.length) * 100
  );

  const formatTimer = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  };

  const setAnswer = (val: string) => {
    setAnswers((prev) => ({ ...prev, [currentQuestion.id]: val }));
  };

  const isLast = currentIndex === orderedQuestions.length - 1;
  const hasShortAnswers = orderedQuestions.some((q) => q.type === 'short_answer');

  return (
    <div
      data-role="student"
      className="h-dvh-ios flex flex-col qz-canvas qz-text overflow-hidden"
    >
      {/* Focused Assessment Header */}
      <header className="pt-safe bg-[var(--qz-bg-secondary)] border-b qz-border shrink-0">
        <div className="max-w-3xl mx-auto px-4 h-14 flex items-center justify-between gap-2">
          <Button
            variant="ghost"
            size="icon"
            onClick={() => setShowExitConfirm(true)}
            aria-label="Leave quiz"
            className="-ml-1"
          >
            <X className="h-5 w-5" />
          </Button>

          <div className="min-w-0 text-center flex-1">
            <p className="text-xs qz-text-muted truncate">{quiz.title}</p>
            <p className="font-mono-tabular text-xs font-semibold qz-text">
              Question {currentIndex + 1} of {orderedQuestions.length}
            </p>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            {remainingSec !== null && (
              <div
                aria-label="Time remaining"
                className={`min-h-[34px] px-2.5 rounded-lg font-mono-tabular text-xs font-semibold flex items-center gap-1.5 border ${
                  remainingSec <= 20
                    ? 'bg-[var(--qz-danger-soft)] border-[var(--qz-danger)]/25 text-[var(--qz-danger)]'
                    : remainingSec <= 60
                      ? 'bg-[var(--qz-warning-soft)] border-[var(--qz-warning)]/25 text-[var(--qz-warning)]'
                      : 'bg-[var(--qz-surface)] qz-border qz-text'
                }`}
              >
                <Clock className="h-3.5 w-3.5" />
                <span>{formatTimer(remainingSec)}</span>
              </div>
            )}

            <Button
              variant="secondary"
              size="icon"
              onClick={() => setShowNavSheet(true)}
              aria-label="Open question navigator"
            >
              <Grid className="h-4 w-4 qz-accent-text" />
            </Button>
          </div>
        </div>

        {/* Linear Progress Indicator */}
        <div className="h-1 w-full bg-[var(--qz-track)]">
          <div
            className="h-full bg-[var(--qz-accent)] transition-transform duration-200 origin-left"
            style={{ transform: `scaleX(${progressPct / 100})` }}
          />
        </div>
      </header>

      {/* Main Single-Question Stage */}
      <main className="flex-1 overflow-y-auto ios-scroll px-4 sm:px-6 py-6 sm:py-8 pl-safe pr-safe">
        <div className="max-w-2xl mx-auto space-y-5">
          {submitError && (
            <div
              role="alert"
              className="rounded-lg bg-[var(--qz-danger-soft)] border border-[var(--qz-danger)]/25 px-4 py-3 text-sm text-[var(--qz-danger)]"
            >
              {submitError}
            </div>
          )}

          <motion.article
            key={currentQuestion.id}
            initial={{ opacity: 0.5, x: slideDir * 8 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ duration: 0.1, ease: [0.16, 1, 0.3, 1] }}
            className="rounded-xl qz-card p-5 sm:p-7 space-y-6"
          >
            <div>
              <Badge tone="accent">
                {currentQuestion.type === 'mcq'
                  ? 'Multiple Choice'
                  : currentQuestion.type === 'true_false'
                    ? 'True or False'
                    : 'Short Answer · AI Grading'}
              </Badge>
              <h2 className="mt-3 font-display text-lg sm:text-xl font-semibold leading-snug qz-text">
                {currentQuestion.prompt}
              </h2>
            </div>

            {currentQuestion.type === 'mcq' && (
              <div className="space-y-2.5">
                {currentQuestion.options.map((opt, idx) => {
                  const selected = answers[currentQuestion.id] === opt;
                  const letter = String.fromCharCode(65 + idx);
                  return (
                    <button
                      key={`${currentQuestion.id}_${idx}`}
                      type="button"
                      onClick={() => setAnswer(opt)}
                      className={`w-full min-h-[54px] rounded-lg p-3.5 text-left border transition-colors flex items-center gap-3.5 active:scale-[0.99] cursor-pointer ${
                        selected
                          ? 'border-[var(--qz-accent)] bg-[var(--qz-accent-soft)]'
                          : 'qz-border qz-well hover:border-[var(--qz-border-strong)] hover:bg-[var(--qz-surface-elevated)]'
                      }`}
                    >
                      <span
                        className={`h-7 w-7 rounded-md font-mono-tabular text-xs font-bold flex items-center justify-center shrink-0 transition-colors ${
                          selected
                            ? 'bg-[var(--qz-accent)] text-[var(--qz-accent-ink)]'
                            : 'bg-[var(--qz-surface)] qz-text-secondary border qz-border'
                        }`}
                      >
                        {selected ? <Check className="h-3.5 w-3.5" /> : letter}
                      </span>
                      <span className="text-sm sm:text-base leading-snug font-medium qz-text">
                        {opt}
                      </span>
                    </button>
                  );
                })}
              </div>
            )}

            {currentQuestion.type === 'true_false' && (
              <div className="grid grid-cols-2 gap-3">
                {['True', 'False'].map((choice) => {
                  const selected = answers[currentQuestion.id] === choice;
                  return (
                    <button
                      key={choice}
                      type="button"
                      onClick={() => setAnswer(choice)}
                      className={`min-h-[68px] rounded-lg p-4 font-display text-base font-semibold border transition-colors flex items-center justify-center gap-2 active:scale-[0.985] cursor-pointer ${
                        selected
                          ? 'border-[var(--qz-accent)] bg-[var(--qz-accent)] text-[var(--qz-accent-ink)]'
                          : 'qz-border qz-well qz-text hover:border-[var(--qz-border-strong)] hover:bg-[var(--qz-surface-elevated)]'
                      }`}
                    >
                      {selected && <Check className="h-4 w-4" />}
                      <span>{choice}</span>
                    </button>
                  );
                })}
              </div>
            )}

            {currentQuestion.type === 'short_answer' && (
              <div>
                <label
                  htmlFor="short-answer-box"
                  className="block text-xs font-medium qz-text-secondary mb-2"
                >
                  Write your response in your own words
                </label>
                <textarea
                  id="short-answer-box"
                  rows={5}
                  maxLength={800}
                  value={answers[currentQuestion.id] || ''}
                  onChange={(e) => setAnswer(e.target.value)}
                  placeholder="Type your answer here..."
                  className="w-full rounded-lg qz-input px-3.5 py-3 text-base leading-relaxed"
                />
                <p className="mt-1.5 text-xs qz-text-muted">
                  Evaluated for conceptual accuracy by AI upon submission.
                </p>
              </div>
            )}
          </motion.article>
        </div>
      </main>

      {/* Bottom Navigation Footer */}
      <footer className="pb-safe bg-[var(--qz-bg-secondary)] border-t qz-border shrink-0">
        <div className="max-w-2xl mx-auto px-4 py-3 flex items-center justify-between gap-3">
          <Button
            variant="secondary"
            size="md"
            disabled={currentIndex === 0 || submitting}
            onClick={() => goToIndex(currentIndex - 1)}
          >
            <ChevronLeft className="h-4 w-4" />
            <span>Previous</span>
          </Button>

          <span className="text-xs font-mono-tabular qz-text-muted">
            {answeredCount}/{orderedQuestions.length} answered
          </span>

          {!isLast ? (
            <Button
              variant="primary"
              size="md"
              disabled={submitting}
              onClick={() => goToIndex(currentIndex + 1)}
            >
              <span>Next</span>
              <ChevronRight className="h-4 w-4" />
            </Button>
          ) : (
            <Button
              variant="primary"
              size="md"
              loading={submitting}
              onClick={() => setShowSubmitConfirm(true)}
            >
              {!submitting && <Send className="h-4 w-4" />}
              <span>
                {submitting
                  ? hasShortAnswers
                    ? 'AI Grading...'
                    : 'Submitting...'
                  : 'Submit Quiz'}
              </span>
            </Button>
          )}
        </div>
      </footer>

      {/* Submission Confirmation */}
      <ModalSheet
        open={showSubmitConfirm}
        onClose={() => setShowSubmitConfirm(false)}
        title="Submit Quiz?"
        maxWidthClass="max-w-sm"
      >
        <p className="text-sm qz-text-secondary leading-relaxed">
          You have answered{' '}
          <span className="font-mono-tabular font-semibold qz-text">
            {answeredCount} of {orderedQuestions.length}
          </span>{' '}
          questions.
          {unansweredCount > 0
            ? ` ${unansweredCount} ${unansweredCount === 1 ? 'question is' : 'questions are'} still unanswered.`
            : ' Every question has a response.'}
        </p>
        <div className="mt-5 grid grid-cols-2 gap-2.5">
          <Button
            variant="secondary"
            size="md"
            onClick={() => setShowSubmitConfirm(false)}
          >
            Review
          </Button>
          <Button
            variant="primary"
            size="md"
            loading={submitting}
            onClick={() => void handleFinalize()}
          >
            Confirm Submit
          </Button>
        </div>
      </ModalSheet>

      {/* Question Navigator */}
      <ModalSheet
        open={showNavSheet}
        onClose={() => setShowNavSheet(false)}
        title="Question Navigator"
        subtitle={`${answeredCount}/${orderedQuestions.length} answered`}
      >
        <div className="grid grid-cols-5 gap-2 max-h-64 overflow-y-auto ios-scroll">
          {orderedQuestions.map((q, idx) => {
            const isDone = (answers[q.id] || '').trim().length > 0;
            const isCurrent = idx === currentIndex;
            return (
              <button
                key={q.id}
                type="button"
                onClick={() => {
                  goToIndex(idx);
                  setShowNavSheet(false);
                }}
                className={`min-h-[42px] rounded-lg font-mono-tabular text-xs font-semibold border transition-colors cursor-pointer ${
                  isCurrent
                    ? 'border-[var(--qz-accent)] bg-[var(--qz-accent)] text-[var(--qz-accent-ink)]'
                    : isDone
                      ? 'border-[var(--qz-success)] bg-[var(--qz-success-soft)] text-[var(--qz-success)]'
                      : 'qz-border qz-well qz-text-secondary hover:border-[var(--qz-border-strong)]'
                }`}
              >
                {idx + 1}
              </button>
            );
          })}
        </div>

        <div className="mt-5 grid grid-cols-2 gap-2.5">
          <Button
            variant="secondary"
            size="md"
            onClick={() => setShowNavSheet(false)}
          >
            Continue
          </Button>
          <Button
            variant="primary"
            size="md"
            disabled={submitting}
            onClick={() => {
              setShowNavSheet(false);
              setShowSubmitConfirm(true);
            }}
          >
            Submit Quiz
          </Button>
        </div>
      </ModalSheet>

      {/* Exit Confirmation */}
      <ModalSheet
        open={showExitConfirm}
        onClose={() => setShowExitConfirm(false)}
        title="Leave Quiz?"
        maxWidthClass="max-w-sm"
      >
        <p className="text-sm qz-text-secondary leading-relaxed">
          Your current answers have not been submitted yet and will be lost if
          you exit.
        </p>
        <div className="mt-5 grid grid-cols-2 gap-2.5">
          <Button
            variant="secondary"
            size="md"
            onClick={() => setShowExitConfirm(false)}
          >
            Stay
          </Button>
          <Button variant="danger" size="md" onClick={onExit}>
            Exit Quiz
          </Button>
        </div>
      </ModalSheet>
    </div>
  );
};
