import React, { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import {
  ArrowRight,
  BookOpen,
  Check,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  GraduationCap,
  Moon,
  RotateCcw,
  Sparkles,
  Sun,
  X,
  XCircle,
} from 'lucide-react';
import type { UserRole } from '../../types/quiz';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { ScoreRing } from '../ui/ScoreRing';

interface DemoQuestion {
  id: string;
  type: 'mcq' | 'true_false';
  prompt: string;
  options: string[];
  correctAnswer: string;
  explanation: string;
}

const DEMO_QUESTIONS: DemoQuestion[] = [
  {
    id: 'demo_1',
    type: 'mcq',
    prompt:
      'Which organelle generates most of a eukaryotic cell’s ATP via oxidative phosphorylation?',
    options: [
      'Mitochondrion',
      'Golgi apparatus',
      'Smooth endoplasmic reticulum',
      'Lysosome',
    ],
    correctAnswer: 'Mitochondrion',
    explanation:
      'The inner mitochondrial membrane houses the electron transport chain and ATP synthase for oxidative phosphorylation.',
  },
  {
    id: 'demo_2',
    type: 'true_false',
    prompt:
      'True or False: Glycolysis requires oxygen to convert glucose into pyruvate.',
    options: ['True', 'False'],
    correctAnswer: 'False',
    explanation:
      'Glycolysis is an anaerobic pathway occurring in the cytoplasm and proceeds without oxygen.',
  },
  {
    id: 'demo_3',
    type: 'mcq',
    prompt:
      'In the Bohr effect, how does elevated CO₂ in active muscle affect hemoglobin?',
    options: [
      'Lowers blood pH, promoting oxygen release to active tissues',
      'Increases hemoglobin affinity to lock oxygen inside red blood cells',
      'Converts hemoglobin directly into myoglobin',
      'Halts ATP synthesis until arterial pressure rises',
    ],
    correctAnswer:
      'Lowers blood pH, promoting oxygen release to active tissues',
    explanation:
      'Higher CO₂ lowers blood pH, shifting the oxygen dissociation curve right where metabolic demand is highest.',
  },
  {
    id: 'demo_4',
    type: 'mcq',
    prompt:
      'What acts as the final electron acceptor at the end of the mitochondrial electron transport chain?',
    options: ['Oxygen', 'Pyruvate', 'NAD⁺', 'Carbon dioxide'],
    correctAnswer: 'Oxygen',
    explanation:
      'Oxygen accepts low-energy electrons and combines with protons to form water, keeping the electron transport chain flowing.',
  },
];

interface GuestDemoProps {
  isDark: boolean;
  onToggleTheme: () => void;
  onExit: () => void;
  onRegisterRole: (role: UserRole) => void;
}

export const GuestDemo: React.FC<GuestDemoProps> = ({
  isDark,
  onToggleTheme,
  onExit,
  onRegisterRole,
}) => {
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [completed, setCompleted] = useState(false);
  const [secondsLeft, setSecondsLeft] = useState(240);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);

  useEffect(() => {
    if (completed) return;
    const timer = window.setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          setCompleted(true);
          return 0;
        }
        return prev - 1;
      });
      setElapsedSeconds((e) => e + 1);
    }, 1000);
    return () => window.clearInterval(timer);
  }, [completed]);

  const current = DEMO_QUESTIONS[index];
  const answeredCount = DEMO_QUESTIONS.filter((q) => Boolean(answers[q.id])).length;
  const correctCount = DEMO_QUESTIONS.filter(
    (q) => answers[q.id] === q.correctAnswer
  ).length;
  const percentage = Math.round((correctCount / DEMO_QUESTIONS.length) * 100);

  const formatClock = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  };

  const resetDemo = () => {
    setAnswers({});
    setIndex(0);
    setSecondsLeft(240);
    setElapsedSeconds(0);
    setCompleted(false);
  };

  return (
    <div
      data-role="student"
      className="min-h-dvh-ios flex flex-col qz-canvas qz-text pt-safe pb-safe"
    >
      {/* Top Bar */}
      <header className="border-b qz-border bg-[var(--qz-nav-bg)] backdrop-blur-md">
        <div className="max-w-2xl mx-auto px-4 h-14 flex items-center justify-between gap-3">
          <Button
            variant="ghost"
            size="icon"
            onClick={onExit}
            aria-label="Exit guest demo"
          >
            <X className="h-5 w-5" />
          </Button>

          <div className="flex items-center gap-2 min-w-0">
            <Badge tone="accent">Guest Demo</Badge>
            <span className="text-xs font-medium qz-text-secondary truncate hidden sm:inline">
              Sample Biology Assessment
            </span>
          </div>

          <div className="flex items-center gap-2">
            {!completed && (
              <span className="inline-flex items-center gap-1.5 rounded-full qz-well border qz-border px-2.5 py-1 font-mono-tabular text-xs font-semibold qz-text">
                <Clock className="h-3.5 w-3.5 qz-accent-text" />
                {formatClock(secondsLeft)}
              </span>
            )}
            <Button
              variant="secondary"
              size="icon"
              onClick={onToggleTheme}
              aria-label="Toggle color theme"
            >
              {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
          </div>
        </div>

        {!completed && (
          <div className="h-1 w-full bg-[var(--qz-track)]">
            <div
              className="h-full bg-[var(--qz-accent)] transition-all duration-200"
              style={{
                width: `${((index + 1) / DEMO_QUESTIONS.length) * 100}%`,
              }}
            />
          </div>
        )}
      </header>

      <main className="flex-1 w-full max-w-2xl mx-auto px-4 py-6 sm:py-8">
        {!completed ? (
          <motion.div
            key={current.id}
            initial={{ opacity: 0.5, y: 6 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.14 }}
            className="space-y-5"
          >
            <div className="rounded-3xl qz-card p-6 sm:p-7 space-y-5">
              <div className="flex items-center justify-between gap-2">
                <Badge tone="neutral">
                  {current.type === 'mcq' ? 'Multiple Choice' : 'True / False'}
                </Badge>
                <span className="font-mono-tabular text-xs font-semibold qz-text-muted">
                  Question {index + 1} of {DEMO_QUESTIONS.length}
                </span>
              </div>

              <h1 className="font-display text-lg sm:text-xl font-semibold leading-snug qz-text">
                {current.prompt}
              </h1>

              <div
                className={
                  current.type === 'true_false'
                    ? 'grid grid-cols-2 gap-3'
                    : 'space-y-2.5'
                }
              >
                {current.options.map((opt, idx) => {
                  const selected = answers[current.id] === opt;
                  return (
                    <button
                      key={opt}
                      type="button"
                      onClick={() =>
                        setAnswers((prev) => ({ ...prev, [current.id]: opt }))
                      }
                      className={`w-full rounded-2xl p-4 text-left border transition-all flex items-center gap-3 cursor-pointer active:scale-[0.99] ${
                        current.type === 'true_false'
                          ? 'min-h-[68px] justify-center font-semibold'
                          : 'min-h-[54px]'
                      } ${
                        selected
                          ? 'border-[var(--qz-accent)] bg-[var(--qz-accent-soft)]'
                          : 'qz-border qz-well hover:border-[var(--qz-border-strong)]'
                      }`}
                    >
                      {current.type === 'mcq' && (
                        <span
                          className={`h-7 w-7 rounded-lg font-mono-tabular text-xs font-bold flex items-center justify-center shrink-0 ${
                            selected
                              ? 'bg-[var(--qz-accent)] text-[var(--qz-accent-ink)]'
                              : 'bg-[var(--qz-surface)] border qz-border qz-text-secondary'
                          }`}
                        >
                          {selected ? (
                            <Check className="h-3.5 w-3.5" />
                          ) : (
                            String.fromCharCode(65 + idx)
                          )}
                        </span>
                      )}
                      <span className="text-sm sm:text-base font-medium qz-text">
                        {opt}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="flex items-center justify-between gap-3">
              <Button
                variant="secondary"
                size="md"
                disabled={index === 0}
                onClick={() => setIndex((i) => Math.max(0, i - 1))}
              >
                <ChevronLeft className="h-4 w-4" />
                <span>Previous</span>
              </Button>

              <span className="font-mono-tabular text-xs qz-text-muted">
                {answeredCount}/{DEMO_QUESTIONS.length} answered
              </span>

              {index < DEMO_QUESTIONS.length - 1 ? (
                <Button
                  variant="primary"
                  size="md"
                  onClick={() =>
                    setIndex((i) => Math.min(DEMO_QUESTIONS.length - 1, i + 1))
                  }
                >
                  <span>Next</span>
                  <ChevronRight className="h-4 w-4" />
                </Button>
              ) : (
                <Button
                  variant="primary"
                  size="md"
                  onClick={() => setCompleted(true)}
                >
                  <span>Finish Demo</span>
                  <ArrowRight className="h-4 w-4" />
                </Button>
              )}
            </div>
          </motion.div>
        ) : (
          <motion.div
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.18 }}
            className="space-y-5"
          >
            {/* Sample Score Hero */}
            <section className="rounded-3xl qz-card p-6 flex flex-col sm:flex-row items-center gap-6">
              <ScoreRing
                percentage={percentage}
                size={112}
                strokeWidth={8}
                label={`${correctCount}/${DEMO_QUESTIONS.length}`}
              />
              <div className="flex-1 text-center sm:text-left space-y-2">
                <Badge tone="accent">Sample Demo Result</Badge>
                <h2 className="font-serif-editorial text-2xl font-semibold qz-text">
                  {percentage >= 75
                    ? 'Strong mastery!'
                    : 'Great practice run!'}
                </h2>
                <p className="text-xs qz-text-secondary font-mono-tabular">
                  {correctCount} correct ·{' '}
                  {DEMO_QUESTIONS.length - correctCount} missed ·{' '}
                  {formatClock(elapsedSeconds)} elapsed
                </p>
              </div>
              <Button variant="secondary" size="sm" onClick={resetDemo}>
                <RotateCcw className="h-3.5 w-3.5" />
                <span>Retry</span>
              </Button>
            </section>

            {/* Sign-Up Callout */}
            <section className="rounded-3xl qz-student-banner p-5 sm:p-6 space-y-4">
              <div>
                <h3 className="font-display text-base font-bold">
                  Ready for your real workspace?
                </h3>
                <p className="text-xs opacity-85 mt-1">
                  Sign in with Google to join live quizzes or generate your own
                  from PDF and PowerPoint decks.
                </p>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                <button
                  type="button"
                  onClick={() => onRegisterRole('student')}
                  className="min-h-[44px] rounded-full bg-white text-[#08131F] font-semibold text-sm px-4 flex items-center justify-center gap-2 hover:bg-[#E8EFF3] transition-colors cursor-pointer"
                >
                  <BookOpen className="h-4 w-4" />
                  <span>Continue as Student</span>
                </button>
                <button
                  type="button"
                  onClick={() => onRegisterRole('teacher')}
                  className="min-h-[44px] rounded-full bg-[#021C4F] border border-white/25 text-white font-semibold text-sm px-4 flex items-center justify-center gap-2 hover:bg-[#C50337] transition-colors cursor-pointer"
                >
                  <GraduationCap className="h-4 w-4" />
                  <span>Continue as Teacher</span>
                </button>
              </div>
            </section>

            {/* Question Explanations */}
            <div className="space-y-3">
              {DEMO_QUESTIONS.map((q, i) => {
                const chosen = answers[q.id];
                const ok = chosen === q.correctAnswer;
                return (
                  <article
                    key={q.id}
                    className="rounded-2xl qz-card p-4 sm:p-5 space-y-2.5"
                  >
                    <div className="flex items-start justify-between gap-3">
                      <p className="text-sm font-semibold qz-text">
                        <span className="font-mono-tabular qz-text-muted mr-1.5">
                          Q{i + 1}.
                        </span>
                        {q.prompt}
                      </p>
                      {ok ? (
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
                    <p className="text-xs qz-text-muted">
                      Your answer:{' '}
                      <span className="qz-text font-medium">
                        {chosen || '(Skipped)'}
                      </span>{' '}
                      · Correct:{' '}
                      <span className="text-[var(--qz-success)] font-medium">
                        {q.correctAnswer}
                      </span>
                    </p>
                    <p className="text-xs qz-text-secondary flex items-start gap-1.5 pt-1 border-t qz-border">
                      <Sparkles className="h-3.5 w-3.5 qz-accent-text shrink-0 mt-0.5" />
                      <span>{q.explanation}</span>
                    </p>
                  </article>
                );
              })}
            </div>
          </motion.div>
        )}
      </main>
    </div>
  );
};
