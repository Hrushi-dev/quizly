export type UserRole = 'teacher' | 'student';

export type QuizDifficulty = 'easy' | 'medium' | 'hard';

export type QuestionKind = 'mcq' | 'true_false' | 'short_answer';

export type QuizQuestionTypeFilter = QuestionKind | 'mixed';

export interface UserProfile {
  uid: string;
  email: string;
  displayName: string;
  photoURL: string;
  role: UserRole;
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface QuizQuestion {
  id: string;
  type: QuestionKind;
  prompt: string;
  options: string[];
  correctAnswer: string;
  explanation: string;
}

export interface QuizDocument {
  id: string;
  teacherId: string;
  teacherName: string;
  title: string;
  description: string;
  joinCode: string;
  sourceSummary: string;
  difficulty: QuizDifficulty;
  questionType: QuizQuestionTypeFilter;
  timeLimitMinutes: number;
  attemptLimit: number;
  randomizeOrder: boolean;
  isPublished: boolean;
  questions: QuizQuestion[];
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface JoinCodeDocument {
  code: string;
  quizId: string;
  teacherId: string;
  title: string;
  isActive: boolean;
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface AttemptAnswerRecord {
  questionId: string;
  prompt: string;
  type: QuestionKind;
  studentAnswer: string;
  correctAnswer: string;
  isCorrect: boolean;
  explanation: string;
  aiFeedback: string;
}

export interface QuizAttemptDocument {
  id: string;
  quizId: string;
  quizTitle: string;
  joinCode: string;
  teacherId: string;
  studentId: string;
  studentName: string;
  studentEmail: string;
  score: number;
  totalQuestions: number;
  percentage: number;
  durationSeconds: number;
  status: 'completed';
  answers: AttemptAnswerRecord[];
  submittedAt?: unknown;
}

export interface GeneratedQuizPayload {
  title: string;
  description: string;
  sourceSummary: string;
  questions: QuizQuestion[];
}

export interface QuizDraft {
  id?: string;
  title: string;
  description: string;
  sourceSummary: string;
  difficulty: QuizDifficulty;
  questionType: QuizQuestionTypeFilter;
  timeLimitMinutes: number;
  attemptLimit: number;
  randomizeOrder: boolean;
  isPublished: boolean;
  joinCode?: string;
  questions: QuizQuestion[];
}

export interface ShortAnswerGradeRequestItem {
  questionId: string;
  prompt: string;
  correctAnswer: string;
  explanation: string;
  studentAnswer: string;
}

export interface ShortAnswerGradeResultItem {
  questionId: string;
  isCorrect: boolean;
  feedback: string;
}
