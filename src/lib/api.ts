import type {
  GeneratedQuizPayload,
  QuestionKind,
  QuizAttemptDocument,
  QuizDifficulty,
  QuizDocument,
  QuizQuestion,
  QuizQuestionTypeFilter,
  ShortAnswerGradeRequestItem,
  ShortAnswerGradeResultItem,
} from '../types/quiz';
import { timestampToMillis } from './firestoreService';

export async function generateQuizFromSource(params: {
  file?: File | null;
  notesText?: string;
  questionCount: number;
  difficulty: QuizDifficulty;
  questionType: QuizQuestionTypeFilter;
}): Promise<GeneratedQuizPayload> {
  const formData = new FormData();
  if (params.file) {
    formData.append('file', params.file);
  }
  if (params.notesText?.trim()) {
    formData.append('notesText', params.notesText.trim());
  }
  formData.append('questionCount', String(params.questionCount));
  formData.append('difficulty', params.difficulty);
  formData.append('questionType', params.questionType);

  const response = await fetch('/api/quiz/generate', {
    method: 'POST',
    body: formData,
  });

  const data = (await response.json().catch(() => ({}))) as GeneratedQuizPayload & {
    error?: string;
  };

  if (!response.ok) {
    throw new Error(data.error || 'Could not generate quiz. Please try again.');
  }
  return data;
}

export async function regenerateSingleQuestion(params: {
  sourceSummary: string;
  title: string;
  difficulty: QuizDifficulty;
  questionType: QuestionKind;
  existingPrompts: string[];
  currentQuestion: string;
}): Promise<QuizQuestion> {
  const response = await fetch('/api/quiz/regenerate', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(params),
  });

  const data = (await response.json().catch(() => ({}))) as {
    question?: QuizQuestion;
    error?: string;
  };

  if (!response.ok || !data.question) {
    throw new Error(data.error || 'Could not regenerate this question.');
  }
  return data.question;
}

export async function gradeShortAnswersWithAI(
  items: ShortAnswerGradeRequestItem[]
): Promise<ShortAnswerGradeResultItem[]> {
  if (items.length === 0) return [];
  const response = await fetch('/api/quiz/grade', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ items }),
  });

  const data = (await response.json().catch(() => ({}))) as {
    results?: ShortAnswerGradeResultItem[];
    error?: string;
  };

  if (!response.ok || !Array.isArray(data.results)) {
    throw new Error(data.error || 'Short answer grading failed.');
  }
  return data.results;
}

export function buildJoinLink(joinCode: string): string {
  const url = new URL(window.location.href);
  url.search = '';
  url.hash = '';
  url.searchParams.set('code', joinCode.toUpperCase());
  return url.toString();
}

export async function copyTextSafely(text: string): Promise<boolean> {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {
    // Fall through to legacy textarea copy for iOS WKWebView compatibility
  }

  try {
    const textarea = document.createElement('textarea');
    textarea.value = text;
    textarea.setAttribute('readonly', '');
    textarea.style.position = 'fixed';
    textarea.style.top = '-9999px';
    document.body.appendChild(textarea);
    textarea.focus();
    textarea.select();
    const ok = document.execCommand('copy');
    document.body.removeChild(textarea);
    return ok;
  } catch {
    return false;
  }
}

export async function shareJoinQuizLink(
  title: string,
  joinCode: string
): Promise<'shared' | 'copied' | 'failed'> {
  const url = buildJoinLink(joinCode);
  if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
    try {
      await navigator.share({
        title: `Join Quiz: ${title}`,
        text: `Join "${title}" on QUIZLY using code ${joinCode}`,
        url,
      });
      return 'shared';
    } catch (err) {
      if (err instanceof Error && err.name === 'AbortError') {
        return 'failed';
      }
    }
  }
  const copied = await copyTextSafely(url);
  return copied ? 'copied' : 'failed';
}

function escapeCsvCell(value: string | number): string {
  const str = String(value ?? '');
  if (/[",\n\r]/.test(str)) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

export function downloadQuizAnalyticsCsv(
  quiz: QuizDocument,
  attempts: QuizAttemptDocument[]
): void {
  const headers = [
    'Student Name',
    'Student Email',
    'Score',
    'Total Questions',
    'Percentage (%)',
    'Duration (sec)',
    'Submitted At',
    ...quiz.questions.map((_, idx) => `Q${idx + 1} Correct`),
  ];

  const rows = attempts.map((attempt) => {
    const answerMap = new Map(attempt.answers.map((a) => [a.questionId, a]));
    const submittedMs = timestampToMillis(attempt.submittedAt);
    const submittedIso = submittedMs ? new Date(submittedMs).toISOString() : '';
    return [
      attempt.studentName,
      attempt.studentEmail,
      attempt.score,
      attempt.totalQuestions,
      attempt.percentage,
      attempt.durationSeconds,
      submittedIso,
      ...quiz.questions.map((q) => {
        const rec = answerMap.get(q.id);
        return rec ? (rec.isCorrect ? 'Correct' : 'Missed') : 'N/A';
      }),
    ];
  });

  const csvLines = [
    headers.map(escapeCsvCell).join(','),
    ...rows.map((r) => r.map(escapeCsvCell).join(',')),
  ];
  const blob = new Blob([csvLines.join('\r\n')], {
    type: 'text/csv;charset=utf-8;',
  });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  const slug = quiz.title
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '')
    .slice(0, 40) || 'quiz';
  link.href = url;
  link.download = `${slug}-${quiz.joinCode}-analytics.csv`;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
