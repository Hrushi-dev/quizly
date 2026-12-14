import React, { useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  ArrowUp,
  Check,
  Eye,
  Plus,
  RefreshCw,
  Save,
  Send,
  Trash2,
} from 'lucide-react';
import { regenerateSingleQuestion } from '../../lib/api';
import type {
  QuestionKind,
  QuizDraft,
  QuizQuestion,
} from '../../types/quiz';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { QuizPreviewModal } from './QuizPreviewModal';

interface QuizEditorProps {
  initialDraft: QuizDraft;
  saving: boolean;
  onCancel: () => void;
  onSave: (draft: QuizDraft, publish: boolean) => Promise<void>;
  onNotify: (message: string) => void;
}

export const QuizEditor: React.FC<QuizEditorProps> = ({
  initialDraft,
  saving,
  onCancel,
  onSave,
  onNotify,
}) => {
  const [draft, setDraft] = useState<QuizDraft>(initialDraft);
  const [regeneratingId, setRegeneratingId] = useState<string | null>(null);
  const [previewOpen, setPreviewOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const updateQuestion = (
    id: string,
    updater: (q: QuizQuestion) => QuizQuestion
  ) => {
    setDraft((prev) => ({
      ...prev,
      questions: prev.questions.map((q) => (q.id === id ? updater(q) : q)),
    }));
  };

  const handleChangeQuestionType = (id: string, nextType: QuestionKind) => {
    updateQuestion(id, (q) => {
      if (nextType === q.type) return q;
      if (nextType === 'true_false') {
        return {
          ...q,
          type: 'true_false',
          options: ['True', 'False'],
          correctAnswer: 'True',
        };
      }
      if (nextType === 'short_answer') {
        return {
          ...q,
          type: 'short_answer',
          options: [],
          correctAnswer: q.correctAnswer || '',
        };
      }
      const nextOptions =
        q.options.length >= 2
          ? q.options
          : ['Option A', 'Option B', 'Option C', 'Option D'];
      return {
        ...q,
        type: 'mcq',
        options: nextOptions,
        correctAnswer: nextOptions.includes(q.correctAnswer)
          ? q.correctAnswer
          : nextOptions[0],
      };
    });
  };

  const handleUpdateOption = (
    questionId: string,
    optIndex: number,
    value: string
  ) => {
    updateQuestion(questionId, (q) => {
      const oldValue = q.options[optIndex];
      const nextOptions = q.options.map((o, idx) =>
        idx === optIndex ? value : o
      );
      const nextCorrect =
        q.correctAnswer === oldValue ? value : q.correctAnswer;
      return { ...q, options: nextOptions, correctAnswer: nextCorrect };
    });
  };

  const handleAddOption = (questionId: string) => {
    updateQuestion(questionId, (q) => {
      if (q.options.length >= 6) return q;
      return {
        ...q,
        options: [...q.options, `Option ${q.options.length + 1}`],
      };
    });
  };

  const handleRemoveOption = (questionId: string, optIndex: number) => {
    updateQuestion(questionId, (q) => {
      if (q.options.length <= 2) return q;
      const removed = q.options[optIndex];
      const nextOptions = q.options.filter((_, idx) => idx !== optIndex);
      const nextCorrect =
        q.correctAnswer === removed ? nextOptions[0] : q.correctAnswer;
      return { ...q, options: nextOptions, correctAnswer: nextCorrect };
    });
  };

  const handleMoveQuestion = (index: number, direction: -1 | 1) => {
    const target = index + direction;
    if (target < 0 || target >= draft.questions.length) return;
    setDraft((prev) => {
      const next = [...prev.questions];
      const [item] = next.splice(index, 1);
      next.splice(target, 0, item);
      return { ...prev, questions: next };
    });
  };

  const handleDeleteQuestion = (id: string) => {
    if (draft.questions.length <= 1) {
      setError('A quiz must have at least one question.');
      return;
    }
    setDraft((prev) => ({
      ...prev,
      questions: prev.questions.filter((q) => q.id !== id),
    }));
  };

  const handleAddManualQuestion = () => {
    if (draft.questions.length >= 30) {
      onNotify('Maximum of 30 questions per quiz reached.');
      return;
    }
    const newQ: QuizQuestion = {
      id: `q_${Date.now()}_${draft.questions.length + 1}`,
      type: 'mcq',
      prompt: '',
      options: ['Option A', 'Option B', 'Option C', 'Option D'],
      correctAnswer: 'Option A',
      explanation: '',
    };
    setDraft((prev) => ({ ...prev, questions: [...prev.questions, newQ] }));
  };

  const handleRegenerate = async (q: QuizQuestion) => {
    setRegeneratingId(q.id);
    setError(null);
    try {
      const replacement = await regenerateSingleQuestion({
        sourceSummary: draft.sourceSummary,
        title: draft.title,
        difficulty: draft.difficulty,
        questionType: q.type,
        existingPrompts: draft.questions
          .filter((item) => item.id !== q.id)
          .map((item) => item.prompt),
        currentQuestion: q.prompt,
      });
      updateQuestion(q.id, () => ({ ...replacement, id: q.id }));
      onNotify('Question regenerated with AI.');
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Could not regenerate question.'
      );
    } finally {
      setRegeneratingId(null);
    }
  };

  const validateAndSubmit = async (publish: boolean) => {
    setError(null);
    if (!draft.title.trim()) {
      setError('Please enter a quiz title.');
      return;
    }
    if (draft.questions.length === 0) {
      setError('Add at least one question before saving.');
      return;
    }
    for (let i = 0; i < draft.questions.length; i++) {
      const q = draft.questions[i];
      if (!q.prompt.trim()) {
        setError(`Question ${i + 1} is missing its prompt text.`);
        return;
      }
      if (q.type === 'mcq') {
        const filled = q.options.map((o) => o.trim()).filter(Boolean);
        if (filled.length < 2) {
          setError(`Question ${i + 1} needs at least 2 answer options.`);
          return;
        }
        if (!filled.includes(q.correctAnswer.trim())) {
          setError(
            `Question ${i + 1} needs a selected correct answer matching an option.`
          );
          return;
        }
      } else if (!q.correctAnswer.trim()) {
        setError(`Question ${i + 1} is missing its correct answer.`);
        return;
      }
    }

    await onSave({ ...draft, isPublished: publish }, publish);
  };

  return (
    <div className="space-y-6 pb-8 max-w-4xl">
      {/* Top Bar Actions */}
      <div className="flex flex-wrap items-center justify-between gap-3 pb-4 border-b qz-border">
        <Button variant="secondary" size="sm" onClick={onCancel}>
          <ArrowLeft className="h-4 w-4" />
          <span>Back</span>
        </Button>

        <div className="flex items-center gap-2 flex-wrap">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => setPreviewOpen(true)}
            disabled={draft.questions.length === 0}
          >
            <Eye className="h-4 w-4" />
            <span>Preview</span>
          </Button>
          <Button
            variant="secondary"
            size="sm"
            disabled={saving}
            onClick={() => void validateAndSubmit(false)}
          >
            <Save className="h-4 w-4" />
            <span>Save Draft</span>
          </Button>
          <Button
            variant="primary"
            size="sm"
            loading={saving}
            onClick={() => void validateAndSubmit(true)}
          >
            {!saving && <Send className="h-4 w-4" />}
            <span>{draft.isPublished ? 'Save & Update' : 'Publish & Share'}</span>
          </Button>
        </div>
      </div>

      {error && (
        <div
          role="alert"
          className="rounded-lg bg-[var(--qz-danger-soft)] border border-[var(--qz-danger)]/25 px-4 py-3 text-sm text-[var(--qz-danger)]"
        >
          {error}
        </div>
      )}

      {/* Quiz Details & Publishing Settings */}
      <section className="rounded-xl qz-card p-5 sm:p-6 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="font-display text-base font-semibold qz-text">
              Assessment Settings
            </h2>
            <p className="text-xs qz-text-muted mt-0.5">
              {draft.questions.length} questions · {draft.difficulty} difficulty
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Badge tone={draft.isPublished ? 'success' : 'neutral'}>
              {draft.isPublished ? 'Published' : 'Draft'}
            </Badge>
            {draft.joinCode && (
              <Badge tone="accent" className="font-mono-tabular">
                Code {draft.joinCode}
              </Badge>
            )}
          </div>
        </div>

        <div className="grid grid-cols-1 gap-4">
          <div>
            <label
              htmlFor="quiz-title-input"
              className="block text-xs font-medium qz-text-secondary mb-1.5"
            >
              Quiz Title
            </label>
            <input
              id="quiz-title-input"
              type="text"
              maxLength={180}
              value={draft.title}
              onChange={(e) =>
                setDraft((p) => ({ ...p, title: e.target.value }))
              }
              className="w-full min-h-[42px] rounded-lg qz-input px-3.5 text-sm"
            />
          </div>

          <div>
            <label
              htmlFor="quiz-desc-input"
              className="block text-xs font-medium qz-text-secondary mb-1.5"
            >
              Short Description
            </label>
            <textarea
              id="quiz-desc-input"
              rows={2}
              maxLength={600}
              value={draft.description}
              onChange={(e) =>
                setDraft((p) => ({ ...p, description: e.target.value }))
              }
              className="w-full rounded-lg qz-input px-3.5 py-2.5 text-sm"
            />
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-4 border-t qz-border">
          <div>
            <label
              htmlFor="quiz-timer-select"
              className="block text-xs font-medium qz-text-secondary mb-1.5"
            >
              Countdown Timer
            </label>
            <select
              id="quiz-timer-select"
              value={draft.timeLimitMinutes}
              onChange={(e) =>
                setDraft((p) => ({
                  ...p,
                  timeLimitMinutes: Number(e.target.value),
                }))
              }
              className="w-full min-h-[42px] rounded-lg qz-input px-3 text-sm"
            >
              <option value={0}>No time limit</option>
              <option value={5}>5 minutes</option>
              <option value={10}>10 minutes</option>
              <option value={15}>15 minutes</option>
              <option value={20}>20 minutes</option>
              <option value={30}>30 minutes</option>
              <option value={45}>45 minutes</option>
              <option value={60}>60 minutes</option>
            </select>
          </div>

          <div>
            <label
              htmlFor="quiz-attempts-select"
              className="block text-xs font-medium qz-text-secondary mb-1.5"
            >
              Attempt Limit
            </label>
            <select
              id="quiz-attempts-select"
              value={draft.attemptLimit}
              onChange={(e) =>
                setDraft((p) => ({
                  ...p,
                  attemptLimit: Number(e.target.value),
                }))
              }
              className="w-full min-h-[42px] rounded-lg qz-input px-3 text-sm"
            >
              <option value={1}>1 attempt</option>
              <option value={2}>2 attempts</option>
              <option value={3}>3 attempts</option>
              <option value={5}>5 attempts</option>
              <option value={0}>Unlimited attempts</option>
            </select>
          </div>

          <div className="flex items-center justify-between sm:flex-col sm:items-start sm:justify-center gap-1.5 pt-1">
            <span className="text-xs font-medium qz-text-secondary">
              Randomize Order
            </span>
            <button
              type="button"
              role="switch"
              aria-checked={draft.randomizeOrder}
              onClick={() =>
                setDraft((p) => ({ ...p, randomizeOrder: !p.randomizeOrder }))
              }
              className={`min-h-[40px] inline-flex items-center gap-2.5 text-sm font-medium cursor-pointer ${
                draft.randomizeOrder ? 'qz-accent-text' : 'qz-text-muted'
              }`}
            >
              <span
                className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                  draft.randomizeOrder
                    ? 'bg-[var(--qz-accent)]'
                    : 'bg-[var(--qz-track)]'
                }`}
              >
                <span
                  className={`inline-block h-4.5 w-4.5 transform rounded-full bg-white dark:bg-[#090D12] shadow-xs transition-transform ${
                    draft.randomizeOrder ? 'translate-x-5.5' : 'translate-x-1'
                  }`}
                />
              </span>
              <span>{draft.randomizeOrder ? 'On' : 'Off'}</span>
            </button>
          </div>
        </div>
      </section>

      {/* Distraction-Free Question Editor */}
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="font-display text-base font-semibold qz-text">
            Questions ({draft.questions.length} / 30)
          </h3>
        </div>

        {draft.questions.map((q, index) => {
          const isRegenerating = regeneratingId === q.id;
          return (
            <article
              key={q.id}
              className="rounded-xl qz-card p-5 space-y-4"
            >
              {/* Question Header Controls */}
              <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b qz-border">
                <div className="flex items-center gap-2.5">
                  <span className="h-7 px-2 rounded-md bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] font-mono-tabular text-xs font-semibold qz-accent-text inline-flex items-center">
                    Q{index + 1}
                  </span>
                  <select
                    aria-label={`Question ${index + 1} type`}
                    value={q.type}
                    onChange={(e) =>
                      handleChangeQuestionType(
                        q.id,
                        e.target.value as QuestionKind
                      )
                    }
                    className="min-h-[36px] rounded-lg qz-input px-2.5 text-xs font-medium"
                  >
                    <option value="mcq">Multiple Choice</option>
                    <option value="true_false">True / False</option>
                    <option value="short_answer">Short Answer</option>
                  </select>
                </div>

                <div className="flex items-center gap-1">
                  <Button
                    variant="outline"
                    size="sm"
                    loading={isRegenerating}
                    onClick={() => void handleRegenerate(q)}
                    title="Regenerate this question with AI"
                  >
                    {!isRegenerating && <RefreshCw className="h-3.5 w-3.5" />}
                    <span>Regenerate</span>
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    disabled={index === 0}
                    onClick={() => handleMoveQuestion(index, -1)}
                    aria-label="Move question up"
                  >
                    <ArrowUp className="h-4 w-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    disabled={index === draft.questions.length - 1}
                    onClick={() => handleMoveQuestion(index, 1)}
                    aria-label="Move question down"
                  >
                    <ArrowDown className="h-4 w-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={() => handleDeleteQuestion(q.id)}
                    aria-label="Delete question"
                    className="text-[var(--qz-danger)] hover:bg-[var(--qz-danger-soft)] hover:text-[var(--qz-danger)]"
                  >
                    <Trash2 className="h-4 w-4" />
                  </Button>
                </div>
              </div>

              {/* Prompt */}
              <div>
                <label className="block text-xs font-medium qz-text-secondary mb-1.5">
                  Question Prompt
                </label>
                <textarea
                  rows={2}
                  maxLength={500}
                  value={q.prompt}
                  onChange={(e) =>
                    updateQuestion(q.id, (prev) => ({
                      ...prev,
                      prompt: e.target.value,
                    }))
                  }
                  placeholder="Enter the question..."
                  className="w-full rounded-lg qz-input px-3.5 py-2.5 text-sm"
                />
              </div>

              {/* Type-Specific Answer Editor */}
              {q.type === 'mcq' && (
                <div className="space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-medium qz-text-secondary">
                      Options (select the correct answer)
                    </span>
                    {q.options.length < 6 && (
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => handleAddOption(q.id)}
                        className="qz-accent-text"
                      >
                        <Plus className="h-3.5 w-3.5" />
                        <span>Add Option</span>
                      </Button>
                    )}
                  </div>

                  {q.options.map((opt, optIdx) => {
                    const isCorrect =
                      q.correctAnswer === opt && opt.trim().length > 0;
                    return (
                      <div key={optIdx} className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            updateQuestion(q.id, (prev) => ({
                              ...prev,
                              correctAnswer: opt,
                            }))
                          }
                          aria-label={`Mark option ${optIdx + 1} as correct`}
                          className={`min-h-[40px] min-w-[40px] rounded-lg flex items-center justify-center border transition-colors shrink-0 cursor-pointer ${
                            isCorrect
                              ? 'bg-[var(--qz-success)] border-[var(--qz-success)] text-white'
                              : 'qz-border qz-well qz-text-muted hover:border-[var(--qz-border-strong)]'
                          }`}
                        >
                          <Check className="h-4 w-4" />
                        </button>
                        <input
                          type="text"
                          maxLength={220}
                          value={opt}
                          onChange={(e) =>
                            handleUpdateOption(q.id, optIdx, e.target.value)
                          }
                          className="flex-1 min-h-[40px] rounded-lg qz-input px-3 text-sm"
                        />
                        {q.options.length > 2 && (
                          <Button
                            variant="ghost"
                            size="icon"
                            onClick={() => handleRemoveOption(q.id, optIdx)}
                            aria-label="Remove option"
                            className="text-[var(--qz-text-muted)] hover:text-[var(--qz-danger)] hover:bg-[var(--qz-danger-soft)]"
                          >
                            <Trash2 className="h-4 w-4" />
                          </Button>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}

              {q.type === 'true_false' && (
                <div>
                  <span className="block text-xs font-medium qz-text-secondary mb-2">
                    Correct Answer
                  </span>
                  <div className="grid grid-cols-2 gap-2.5">
                    {['True', 'False'].map((choice) => {
                      const active = q.correctAnswer === choice;
                      return (
                        <Button
                          key={choice}
                          variant={active ? 'outline' : 'secondary'}
                          size="md"
                          onClick={() =>
                            updateQuestion(q.id, (prev) => ({
                              ...prev,
                              correctAnswer: choice,
                            }))
                          }
                          className={
                            active
                              ? 'border-[var(--qz-success)] bg-[var(--qz-success-soft)] text-[var(--qz-success)]'
                              : ''
                          }
                        >
                          {active && <Check className="h-4 w-4" />}
                          <span>{choice}</span>
                        </Button>
                      );
                    })}
                  </div>
                </div>
              )}

              {q.type === 'short_answer' && (
                <div>
                  <label className="block text-xs font-medium qz-text-secondary mb-1.5">
                    Model Answer (used by AI for semantic grading)
                  </label>
                  <input
                    type="text"
                    maxLength={300}
                    value={q.correctAnswer}
                    onChange={(e) =>
                      updateQuestion(q.id, (prev) => ({
                        ...prev,
                        correctAnswer: e.target.value,
                      }))
                    }
                    placeholder="Concise reference answer..."
                    className="w-full min-h-[40px] rounded-lg qz-input px-3.5 text-sm"
                  />
                </div>
              )}

              {/* AI Explanation */}
              <div>
                <label className="block text-xs font-medium qz-text-secondary mb-1.5">
                  AI Explanation (shown after submission)
                </label>
                <textarea
                  rows={2}
                  maxLength={600}
                  value={q.explanation}
                  onChange={(e) =>
                    updateQuestion(q.id, (prev) => ({
                      ...prev,
                      explanation: e.target.value,
                    }))
                  }
                  placeholder="Brief explanation of why this answer is correct..."
                  className="w-full rounded-lg qz-input px-3.5 py-2 text-sm"
                />
              </div>
            </article>
          );
        })}

        {draft.questions.length < 30 && (
          <Button
            variant="secondary"
            size="lg"
            fullWidth
            onClick={handleAddManualQuestion}
            className="border-dashed qz-accent-text"
          >
            <Plus className="h-4 w-4" />
            <span>Add Question Manually</span>
          </Button>
        )}
      </div>

      <QuizPreviewModal
        open={previewOpen}
        onClose={() => setPreviewOpen(false)}
        title={draft.title}
        timeLimitMinutes={draft.timeLimitMinutes}
        questions={draft.questions}
      />
    </div>
  );
};
