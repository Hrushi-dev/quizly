import React, { useEffect, useRef, useState } from 'react';
import {
  CheckCircle2,
  FileText,
  FileUp,
  Loader2,
  Minus,
  Plus,
  Sparkles,
  Trash2,
  Wand2,
} from 'lucide-react';
import { generateQuizFromSource } from '../../lib/api';
import type {
  QuizDifficulty,
  QuizDraft,
  QuizQuestionTypeFilter,
} from '../../types/quiz';
import { Button } from '../ui/Button';

interface QuizGeneratorProps {
  onGenerated: (draft: QuizDraft) => void;
}

const SAMPLE_LECTURE_NOTES = `Cellular Respiration & ATP Production — Lecture Summary

1. Glycolysis occurs in the cytoplasm and breaks one 6-carbon glucose molecule into two 3-carbon pyruvate molecules. It produces a net gain of 2 ATP and 2 NADH, and does not require oxygen (anaerobic).
2. Pyruvate Oxidation takes place in the mitochondrial matrix, converting each pyruvate into Acetyl-CoA while releasing CO2 and generating NADH.
3. The Citric Acid Cycle (Krebs Cycle) completes the breakdown of glucose derivatives in the mitochondrial matrix, yielding 2 ATP (or GTP), 6 NADH, 2 FADH2, and 4 CO2 per glucose molecule.
4. Oxidative Phosphorylation occurs across the inner mitochondrial membrane. Electrons from NADH and FADH2 travel through the electron transport chain to oxygen (the final electron acceptor, forming water), pumping protons into the intermembrane space to establish a proton-motive force.
5. Chemiosmosis uses ATP synthase to harness proton flow back into the matrix, synthesizing roughly 26 to 28 ATP per glucose molecule—making oxidative phosphorylation responsible for the vast majority of cellular ATP.`;

const PROGRESS_STAGES = [
  { label: 'Reading lecture material...', pct: 30 },
  { label: 'Drafting questions...', pct: 66 },
  { label: 'Adding AI explanations...', pct: 92 },
];

export const QuizGenerator: React.FC<QuizGeneratorProps> = ({
  onGenerated,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [sourceMode, setSourceMode] = useState<'file' | 'notes'>('file');
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [notesText, setNotesText] = useState('');
  const [questionCount, setQuestionCount] = useState(10);
  const [difficulty, setDifficulty] = useState<QuizDifficulty>('medium');
  const [questionType, setQuestionType] =
    useState<QuizQuestionTypeFilter>('mcq');
  const [generating, setGenerating] = useState(false);
  const [progressStage, setProgressStage] = useState(0);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!generating) {
      setProgressStage(0);
      return;
    }
    const t1 = window.setTimeout(() => setProgressStage(1), 650);
    const t2 = window.setTimeout(() => setProgressStage(2), 1850);
    return () => {
      window.clearTimeout(t1);
      window.clearTimeout(t2);
    };
  }, [generating]);

  const validateAndAcceptFile = (file: File | null) => {
    setError(null);
    if (!file) return;

    const lower = file.name.toLowerCase();
    if (
      !lower.endsWith('.pdf') &&
      !lower.endsWith('.ppt') &&
      !lower.endsWith('.pptx')
    ) {
      setError('Select a .pdf, .ppt, or .pptx file.');
      return;
    }
    if (file.size > 25 * 1024 * 1024) {
      setError('File exceeds 25 MB limit.');
      return;
    }
    setSelectedFile(file);
  };

  const clearFile = () => {
    setSelectedFile(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (sourceMode === 'file' && !selectedFile && notesText.trim().length < 30) {
      setError('Upload a PDF or PowerPoint file first.');
      return;
    }
    if (sourceMode === 'notes' && notesText.trim().length < 30) {
      setError('Paste at least 30 characters of notes.');
      return;
    }

    setGenerating(true);
    try {
      const result = await generateQuizFromSource({
        file: sourceMode === 'file' ? selectedFile : null,
        notesText: notesText.trim(),
        questionCount,
        difficulty,
        questionType,
      });

      onGenerated({
        title: result.title,
        description: result.description,
        sourceSummary: result.sourceSummary,
        difficulty,
        questionType,
        timeLimitMinutes: 15,
        attemptLimit: 1,
        randomizeOrder: true,
        isPublished: false,
        questions: result.questions,
      });
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Failed to generate quiz.'
      );
    } finally {
      setGenerating(false);
    }
  };

  const formatFileSize = (bytes: number) => {
    if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  };

  const activeStage = PROGRESS_STAGES[progressStage] || PROGRESS_STAGES[0];

  return (
    <form onSubmit={handleGenerate} className="space-y-4">
      {/* Source Card */}
      <section className="rounded-2xl qz-card p-5 space-y-4">
        <div
          role="tablist"
          aria-label="Source type"
          className="grid grid-cols-2 p-1 rounded-full qz-segmented"
        >
          <button
            type="button"
            role="tab"
            aria-selected={sourceMode === 'file'}
            onClick={() => {
              setSourceMode('file');
              setError(null);
            }}
            className={`min-h-[38px] rounded-full text-xs font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
              sourceMode === 'file' ? 'qz-segmented-active' : 'qz-text-secondary'
            }`}
          >
            <FileUp className="h-3.5 w-3.5" />
            <span>PDF / PPT</span>
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={sourceMode === 'notes'}
            onClick={() => {
              setSourceMode('notes');
              setError(null);
            }}
            className={`min-h-[38px] rounded-full text-xs font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
              sourceMode === 'notes' ? 'qz-segmented-active' : 'qz-text-secondary'
            }`}
          >
            <FileText className="h-3.5 w-3.5" />
            <span>Paste Notes</span>
          </button>
        </div>

        {sourceMode === 'file' ? (
          <div className="space-y-3">
            <label
              onDragOver={(e) => {
                e.preventDefault();
                setIsDragging(true);
              }}
              onDragLeave={(e) => {
                e.preventDefault();
                setIsDragging(false);
              }}
              onDrop={(e) => {
                e.preventDefault();
                setIsDragging(false);
                validateAndAcceptFile(e.dataTransfer.files?.[0] || null);
              }}
              className="block cursor-pointer group"
            >
              <input
                ref={fileInputRef}
                type="file"
                accept=".pdf,.ppt,.pptx"
                onChange={(e) => validateAndAcceptFile(e.target.files?.[0] || null)}
                className="sr-only"
              />
              <div
                className={`rounded-2xl border border-dashed px-5 py-9 text-center transition-colors ${
                  isDragging
                    ? 'border-[var(--qz-accent)] bg-[var(--qz-accent-soft)]'
                    : 'border-[var(--qz-border-strong)] qz-well group-hover:border-[var(--qz-accent)]'
                }`}
              >
                <div className="mx-auto h-12 w-12 rounded-full bg-[var(--qz-accent-soft)] qz-accent-text flex items-center justify-center">
                  <FileUp className="h-5 w-5" />
                </div>
                <p className="mt-3 text-sm font-semibold qz-text">
                  {selectedFile ? 'Replace document' : 'Tap or drop lecture slides'}
                </p>
                <p className="mt-1 text-xs qz-text-muted">.pdf, .ppt, .pptx · 25 MB max</p>
              </div>
            </label>

            {selectedFile && (
              <div className="flex items-center justify-between gap-3 rounded-2xl bg-[var(--qz-accent-soft)] border border-[var(--qz-accent-border)] px-4 py-2.5">
                <div className="flex items-center gap-3 min-w-0">
                  <CheckCircle2 className="h-4 w-4 text-[var(--qz-success)] shrink-0" />
                  <div className="min-w-0">
                    <p className="text-xs font-semibold qz-text truncate">
                      {selectedFile.name}
                    </p>
                    <p className="text-[11px] qz-text-secondary font-mono-tabular">
                      {formatFileSize(selectedFile.size)}
                    </p>
                  </div>
                </div>
                <Button
                  variant="ghost"
                  size="icon"
                  onClick={clearFile}
                  aria-label="Remove file"
                  className="text-[var(--qz-danger)]"
                >
                  <Trash2 className="h-4 w-4" />
                </Button>
              </div>
            )}
          </div>
        ) : (
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium qz-text-secondary">
                Lecture Notes
              </span>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => {
                  setNotesText(SAMPLE_LECTURE_NOTES);
                  setError(null);
                }}
              >
                <Wand2 className="h-3.5 w-3.5 qz-accent-text" />
                <span>Sample</span>
              </Button>
            </div>
            <textarea
              id="lecture-notes-input"
              rows={6}
              value={notesText}
              onChange={(e) => setNotesText(e.target.value)}
              placeholder="Paste notes or key points..."
              className="w-full rounded-2xl qz-input px-4 py-3 text-sm leading-relaxed"
            />
          </div>
        )}
      </section>

      {/* Compact Settings Card */}
      <section className="rounded-2xl qz-card p-5 space-y-5">
        <div className="flex items-center justify-between">
          <span className="text-xs font-medium qz-text-secondary">
            Questions
          </span>
          <div className="flex items-center gap-2">
            <Button
              variant="secondary"
              size="icon"
              aria-label="Decrease"
              onClick={() => setQuestionCount((c) => Math.max(5, c - 1))}
            >
              <Minus className="h-3.5 w-3.5" />
            </Button>
            <span className="font-mono-tabular text-base font-bold w-8 text-center qz-text">
              {questionCount}
            </span>
            <Button
              variant="secondary"
              size="icon"
              aria-label="Increase"
              onClick={() => setQuestionCount((c) => Math.min(30, c + 1))}
            >
              <Plus className="h-3.5 w-3.5" />
            </Button>
          </div>
        </div>

        <input
          type="range"
          min={5}
          max={30}
          step={1}
          value={questionCount}
          onChange={(e) => setQuestionCount(Number(e.target.value))}
          aria-label="Question count"
          className="w-full accent-[#C50337] h-1.5 cursor-pointer"
        />

        <div className="grid grid-cols-3 p-1 rounded-full qz-segmented">
          {(['easy', 'medium', 'hard'] as const).map((lvl) => (
            <button
              key={lvl}
              type="button"
              onClick={() => setDifficulty(lvl)}
              className={`min-h-[36px] rounded-full text-xs font-medium capitalize transition-colors cursor-pointer ${
                difficulty === lvl ? 'qz-segmented-active' : 'qz-text-secondary'
              }`}
            >
              {lvl}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
          {(
            [
              { id: 'mcq', label: 'MCQ' },
              { id: 'true_false', label: 'True/False' },
              { id: 'short_answer', label: 'Short' },
              { id: 'mixed', label: 'Mixed' },
            ] as const
          ).map((opt) => (
            <Button
              key={opt.id}
              variant={questionType === opt.id ? 'primary' : 'secondary'}
              size="sm"
              onClick={() => setQuestionType(opt.id)}
            >
              {opt.label}
            </Button>
          ))}
        </div>
      </section>

      {generating && (
        <div
          role="status"
          aria-live="polite"
          className="rounded-2xl qz-card p-4 space-y-2.5"
        >
          <div className="flex items-center justify-between text-xs font-medium qz-text">
            <span className="flex items-center gap-2">
              <Loader2 className="h-3.5 w-3.5 animate-spin qz-accent-text" />
              {activeStage.label}
            </span>
            <span className="font-mono-tabular qz-accent-text">
              {activeStage.pct}%
            </span>
          </div>
          <div className="h-1.5 w-full rounded-full bg-[var(--qz-track)] overflow-hidden">
            <div
              className="h-full rounded-full bg-[var(--qz-accent)] transition-all duration-700"
              style={{ width: `${activeStage.pct}%` }}
            />
          </div>
        </div>
      )}

      {error && (
        <div
          role="alert"
          className="rounded-2xl bg-[var(--qz-danger-soft)] border border-[var(--qz-danger)]/25 px-4 py-3 text-xs text-[var(--qz-danger)]"
        >
          {error}
        </div>
      )}

      <Button
        type="submit"
        variant="primary"
        size="lg"
        fullWidth
        loading={generating}
      >
        {!generating && <Sparkles className="h-4 w-4" />}
        <span>
          {generating
            ? `Creating ${questionCount} Questions...`
            : `Generate ${questionCount} Questions`}
        </span>
      </Button>
    </form>
  );
};
