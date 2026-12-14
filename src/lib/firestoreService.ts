import {
  collection,
  doc,
  getDoc,
  getDocs,
  limit,
  query,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  where,
  writeBatch,
} from 'firebase/firestore';
import type { User } from 'firebase/auth';
import { db, handleFirestoreError, OperationType } from './firebase';
import type {
  AttemptAnswerRecord,
  JoinCodeDocument,
  QuizAttemptDocument,
  QuizDocument,
  QuizDraft,
  QuizQuestion,
  UserProfile,
  UserRole,
} from '../types/quiz';

const JOIN_CODE_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

export function generateJoinCode(): string {
  let code = '';
  for (let i = 0; i < 6; i++) {
    code += JOIN_CODE_ALPHABET[Math.floor(Math.random() * JOIN_CODE_ALPHABET.length)];
  }
  return code;
}

export function generateSafeId(prefix: string): string {
  const rand = Math.random().toString(36).slice(2, 10);
  return `${prefix}_${Date.now()}_${rand}`.replace(/[^a-zA-Z0-9_-]/g, '');
}

export function timestampToMillis(value: unknown): number {
  if (!value) return 0;
  if (value instanceof Timestamp) return value.toMillis();
  if (typeof value === 'object' && value !== null && 'seconds' in value) {
    const secs = Number((value as { seconds?: unknown }).seconds ?? 0);
    return secs * 1000;
  }
  if (typeof value === 'number') return value;
  if (typeof value === 'string') {
    const parsed = Date.parse(value);
    return Number.isNaN(parsed) ? 0 : parsed;
  }
  return 0;
}

function sanitizeQuestionsForFirestore(questions: QuizQuestion[]): QuizQuestion[] {
  return questions.slice(0, 30).map((q, idx) => ({
    id: (q.id || `q_${idx + 1}`).replace(/[^a-zA-Z0-9_-]/g, '').slice(0, 64) || `q_${idx + 1}`,
    type: q.type,
    prompt: q.prompt.trim().slice(0, 500) || `Question ${idx + 1}`,
    options:
      q.type === 'true_false'
        ? ['True', 'False']
        : q.type === 'short_answer'
          ? []
          : q.options.slice(0, 6).map((opt) => opt.trim().slice(0, 220)).filter(Boolean),
    correctAnswer: q.correctAnswer.trim().slice(0, 300) || 'Answer',
    explanation: q.explanation.trim().slice(0, 600) || 'Review the lecture concepts.',
  }));
}

export async function getUserProfile(uid: string): Promise<UserProfile | null> {
  const path = `users/${uid}`;
  try {
    const snap = await getDoc(doc(db, 'users', uid));
    if (!snap.exists()) return null;
    return snap.data() as UserProfile;
  } catch (error) {
    handleFirestoreError(error, OperationType.GET, path);
  }
}

export async function createUserProfile(
  firebaseUser: User,
  role: UserRole,
  displayNameInput?: string
): Promise<UserProfile> {
  const path = `users/${firebaseUser.uid}`;
  const cleanName = (
    displayNameInput?.trim() ||
    firebaseUser.displayName?.trim() ||
    firebaseUser.email?.split('@')[0] ||
    'QUIZLY User'
  ).slice(0, 100);

  const payload = {
    uid: firebaseUser.uid,
    email: (firebaseUser.email || '').slice(0, 254),
    displayName: cleanName,
    photoURL: (firebaseUser.photoURL || '').slice(0, 500),
    role,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  try {
    await setDoc(doc(db, 'users', firebaseUser.uid), payload);
    const now = Timestamp.now();
    return {
      uid: payload.uid,
      email: payload.email,
      displayName: payload.displayName,
      photoURL: payload.photoURL,
      role: payload.role,
      createdAt: now,
      updatedAt: now,
    };
  } catch (error) {
    handleFirestoreError(error, OperationType.CREATE, path);
  }
}

export async function updateUserDisplayName(
  uid: string,
  displayName: string
): Promise<void> {
  const path = `users/${uid}`;
  const cleanName = displayName.trim().slice(0, 100);
  if (!cleanName) return;
  try {
    await updateDoc(doc(db, 'users', uid), {
      displayName: cleanName,
      updatedAt: serverTimestamp(),
    });
  } catch (error) {
    handleFirestoreError(error, OperationType.UPDATE, path);
  }
}

async function allocateUniqueJoinCode(): Promise<string> {
  for (let attempt = 0; attempt < 8; attempt++) {
    const candidate = generateJoinCode();
    const snap = await getDoc(doc(db, 'joinCodes', candidate));
    if (!snap.exists()) return candidate;
  }
  return generateJoinCode();
}

export async function saveQuizWithJoinCode(
  teacher: UserProfile,
  draft: QuizDraft
): Promise<QuizDocument> {
  const isEditing = Boolean(draft.id && draft.joinCode);
  const quizId = draft.id || generateSafeId('quiz');
  const joinCode = isEditing
    ? (draft.joinCode as string).toUpperCase()
    : await allocateUniqueJoinCode();

  const cleanQuestions = sanitizeQuestionsForFirestore(draft.questions);
  if (cleanQuestions.length === 0) {
    throw new Error('A quiz must contain at least one question.');
  }

  const title = draft.title.trim().slice(0, 180) || 'Untitled Quiz';
  const description = draft.description.trim().slice(0, 600);
  const sourceSummary = draft.sourceSummary.trim().slice(0, 6000);
  const timeLimitMinutes = Math.max(0, Math.min(180, Math.round(Number(draft.timeLimitMinutes) || 0)));
  const attemptLimit = Math.max(0, Math.min(20, Math.round(Number(draft.attemptLimit) || 0)));

  const quizRef = doc(db, 'quizzes', quizId);
  const codeRef = doc(db, 'joinCodes', joinCode);

  const path = `quizzes/${quizId}`;
  try {
    const batch = writeBatch(db);

    if (isEditing) {
      batch.update(quizRef, {
        title,
        description,
        sourceSummary,
        difficulty: draft.difficulty,
        questionType: draft.questionType,
        timeLimitMinutes,
        attemptLimit,
        randomizeOrder: Boolean(draft.randomizeOrder),
        isPublished: Boolean(draft.isPublished),
        questions: cleanQuestions,
        updatedAt: serverTimestamp(),
      });
      batch.update(codeRef, {
        title,
        isActive: Boolean(draft.isPublished),
        updatedAt: serverTimestamp(),
      });
    } else {
      batch.set(quizRef, {
        id: quizId,
        teacherId: teacher.uid,
        teacherName: teacher.displayName.slice(0, 100),
        title,
        description,
        joinCode,
        sourceSummary,
        difficulty: draft.difficulty,
        questionType: draft.questionType,
        timeLimitMinutes,
        attemptLimit,
        randomizeOrder: Boolean(draft.randomizeOrder),
        isPublished: Boolean(draft.isPublished),
        questions: cleanQuestions,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });

      batch.set(codeRef, {
        code: joinCode,
        quizId,
        teacherId: teacher.uid,
        title,
        isActive: Boolean(draft.isPublished),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }

    await batch.commit();
    const now = Timestamp.now();
    return {
      id: quizId,
      teacherId: teacher.uid,
      teacherName: teacher.displayName.slice(0, 100),
      title,
      description,
      joinCode,
      sourceSummary,
      difficulty: draft.difficulty,
      questionType: draft.questionType,
      timeLimitMinutes,
      attemptLimit,
      randomizeOrder: Boolean(draft.randomizeOrder),
      isPublished: Boolean(draft.isPublished),
      questions: cleanQuestions,
      createdAt: now,
      updatedAt: now,
    };
  } catch (error) {
    handleFirestoreError(
      error,
      isEditing ? OperationType.UPDATE : OperationType.CREATE,
      path
    );
  }
}

export async function listTeacherQuizzes(teacherId: string): Promise<QuizDocument[]> {
  const path = 'quizzes';
  try {
    const q = query(
      collection(db, 'quizzes'),
      where('teacherId', '==', teacherId),
      limit(50)
    );
    const snap = await getDocs(q);
    const rows = snap.docs.map((d) => d.data() as QuizDocument);
    rows.sort((a, b) => timestampToMillis(b.updatedAt) - timestampToMillis(a.updatedAt));
    return rows;
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function deleteQuizAndJoinCode(quiz: QuizDocument): Promise<void> {
  const path = `quizzes/${quiz.id}`;
  try {
    const batch = writeBatch(db);
    batch.delete(doc(db, 'quizzes', quiz.id));
    batch.delete(doc(db, 'joinCodes', quiz.joinCode));
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.DELETE, path);
  }
}

export async function lookupQuizByJoinCode(rawCode: string): Promise<{
  quiz: QuizDocument;
  joinCodeDoc: JoinCodeDocument;
} | null> {
  const code = rawCode.trim().toUpperCase().replace(/[^A-Z0-9]/g, '');
  if (code.length !== 6) return null;

  const codePath = `joinCodes/${code}`;
  let joinCodeDoc: JoinCodeDocument | null = null;
  try {
    const codeSnap = await getDoc(doc(db, 'joinCodes', code));
    if (!codeSnap.exists()) return null;
    joinCodeDoc = codeSnap.data() as JoinCodeDocument;
    if (!joinCodeDoc.isActive) return null;
  } catch (error) {
    handleFirestoreError(error, OperationType.GET, codePath);
  }

  const quizPath = `quizzes/${joinCodeDoc.quizId}`;
  try {
    const quizSnap = await getDoc(doc(db, 'quizzes', joinCodeDoc.quizId));
    if (!quizSnap.exists()) return null;
    const quiz = quizSnap.data() as QuizDocument;
    if (!quiz.isPublished) return null;
    return { quiz, joinCodeDoc };
  } catch (error) {
    handleFirestoreError(error, OperationType.GET, quizPath);
  }
}

export async function listStudentAttempts(
  studentId: string
): Promise<QuizAttemptDocument[]> {
  const path = 'attempts';
  try {
    const q = query(
      collection(db, 'attempts'),
      where('studentId', '==', studentId),
      limit(60)
    );
    const snap = await getDocs(q);
    const rows = snap.docs.map((d) => d.data() as QuizAttemptDocument);
    rows.sort((a, b) => timestampToMillis(b.submittedAt) - timestampToMillis(a.submittedAt));
    return rows;
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function getStudentAttemptsForQuiz(
  studentId: string,
  quizId: string
): Promise<QuizAttemptDocument[]> {
  const all = await listStudentAttempts(studentId);
  return all.filter((a) => a.quizId === quizId);
}

export async function listQuizAttemptsForTeacher(
  teacherId: string,
  quizId: string
): Promise<QuizAttemptDocument[]> {
  const path = 'attempts';
  try {
    const q = query(
      collection(db, 'attempts'),
      where('teacherId', '==', teacherId),
      limit(200)
    );
    const snap = await getDocs(q);
    const rows = snap.docs
      .map((d) => d.data() as QuizAttemptDocument)
      .filter((a) => a.quizId === quizId);
    rows.sort((a, b) => timestampToMillis(b.submittedAt) - timestampToMillis(a.submittedAt));
    return rows;
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function listAllTeacherAttempts(
  teacherId: string
): Promise<QuizAttemptDocument[]> {
  const path = 'attempts';
  try {
    const q = query(
      collection(db, 'attempts'),
      where('teacherId', '==', teacherId),
      limit(200)
    );
    const snap = await getDocs(q);
    const rows = snap.docs.map((d) => d.data() as QuizAttemptDocument);
    rows.sort((a, b) => timestampToMillis(b.submittedAt) - timestampToMillis(a.submittedAt));
    return rows;
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function submitQuizAttempt(params: {
  quiz: QuizDocument;
  student: UserProfile;
  answers: AttemptAnswerRecord[];
  durationSeconds: number;
}): Promise<QuizAttemptDocument> {
  const attemptId = generateSafeId('att');
  const path = `attempts/${attemptId}`;
  const cleanAnswers = params.answers.slice(0, 30).map((a) => ({
    questionId: a.questionId.slice(0, 64),
    prompt: a.prompt.slice(0, 500),
    type: a.type,
    studentAnswer: a.studentAnswer.slice(0, 800),
    correctAnswer: a.correctAnswer.slice(0, 300),
    isCorrect: Boolean(a.isCorrect),
    explanation: a.explanation.slice(0, 600),
    aiFeedback: a.aiFeedback.slice(0, 300),
  }));

  const totalQuestions = Math.max(1, cleanAnswers.length);
  const score = cleanAnswers.filter((a) => a.isCorrect).length;
  const percentage = Math.round((score / totalQuestions) * 100);
  const durationSeconds = Math.max(0, Math.min(86400, Math.round(params.durationSeconds)));

  const payload = {
    id: attemptId,
    quizId: params.quiz.id,
    quizTitle: params.quiz.title.slice(0, 180),
    joinCode: params.quiz.joinCode,
    teacherId: params.quiz.teacherId,
    studentId: params.student.uid,
    studentName: params.student.displayName.slice(0, 100),
    studentEmail: params.student.email.slice(0, 254),
    score,
    totalQuestions,
    percentage,
    durationSeconds,
    status: 'completed' as const,
    answers: cleanAnswers,
    submittedAt: serverTimestamp(),
  };

  try {
    await setDoc(doc(db, 'attempts', attemptId), payload);
    return {
      ...payload,
      submittedAt: Timestamp.now(),
    };
  } catch (error) {
    handleFirestoreError(error, OperationType.CREATE, path);
  }
}
