/**
 * Security Rules Verification Suite (Phase 0 TDD Spec)
 * Verifies that all "Dirty Dozen" adversarial payloads are rejected with PERMISSION_DENIED
 * against firestore.rules.
 */

export interface DirtyDozenCase {
  id: number;
  name: string;
  operation: 'get' | 'list' | 'create' | 'update' | 'delete';
  path: string;
  actor: {
    uid: string;
    email: string;
    emailVerified: boolean;
    role: 'teacher' | 'student' | 'admin';
  };
  payload?: Record<string, unknown>;
  expected: 'PERMISSION_DENIED';
  enforcedBy: string;
}

export const DIRTY_DOZEN_CASES: DirtyDozenCase[] = [
  {
    id: 1,
    name: 'Shadow Field Injection on User Create',
    operation: 'create',
    path: '/users/student_1',
    actor: { uid: 'student_1', email: 's1@school.edu', emailVerified: true, role: 'student' },
    payload: {
      uid: 'student_1',
      email: 's1@school.edu',
      displayName: 'Student One',
      photoURL: '',
      role: 'student',
      isAdmin: true,
    },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'isValidUserProfile keys().hasOnly()',
  },
  {
    id: 2,
    name: 'Role Escalation on User Update',
    operation: 'update',
    path: '/users/student_1',
    actor: { uid: 'student_1', email: 's1@school.edu', emailVerified: true, role: 'student' },
    payload: { role: 'teacher' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'affectedKeys().hasOnly([displayName, updatedAt]) && incoming().role == existing().role',
  },
  {
    id: 3,
    name: 'PII Cross-User Read',
    operation: 'get',
    path: '/users/teacher_1',
    actor: { uid: 'student_1', email: 's1@school.edu', emailVerified: true, role: 'student' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'users get restricted strictly to isOwner(userId) || isAdmin()',
  },
  {
    id: 4,
    name: 'Unverified Email Admin Spoofing',
    operation: 'get',
    path: '/users/teacher_1',
    actor: { uid: 'attacker', email: 'hrushikesh.leader@gmail.com', emailVerified: false, role: 'student' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'isAdmin() requires request.auth.token.email_verified == true',
  },
  {
    id: 5,
    name: 'Student Creating Quiz',
    operation: 'create',
    path: '/quizzes/quiz_fake_1',
    actor: { uid: 'student_1', email: 's1@school.edu', emailVerified: true, role: 'student' },
    payload: { id: 'quiz_fake_1', teacherId: 'student_1', title: 'Fake Quiz' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'isTeacher() checks /users/{uid}.data.role == teacher',
  },
  {
    id: 6,
    name: 'Quiz Ownership Spoofing',
    operation: 'create',
    path: '/quizzes/quiz_spoof_1',
    actor: { uid: 'teacher_1', email: 't1@school.edu', emailVerified: true, role: 'teacher' },
    payload: { id: 'quiz_spoof_1', teacherId: 'teacher_2', title: 'Spoofed' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'isValidQuiz enforces data.teacherId == request.auth.uid',
  },
  {
    id: 7,
    name: 'Orphaned Quiz Without Atomic JoinCode',
    operation: 'create',
    path: '/quizzes/quiz_orphan_1',
    actor: { uid: 'teacher_1', email: 't1@school.edu', emailVerified: true, role: 'teacher' },
    payload: { id: 'quiz_orphan_1', teacherId: 'teacher_1', joinCode: 'ABCD23' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'existsAfter(/databases/$(database)/documents/joinCodes/$(incoming().joinCode))',
  },
  {
    id: 8,
    name: 'Resource Poisoning via Oversized ID',
    operation: 'create',
    path: `/quizzes/${'a'.repeat(300)}`,
    actor: { uid: 'teacher_1', email: 't1@school.edu', emailVerified: true, role: 'teacher' },
    payload: { title: 'x'.repeat(5000) },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'isValidId(quizId) && data.title.size() <= 180',
  },
  {
    id: 9,
    name: 'Value Poisoning on Quiz Update',
    operation: 'update',
    path: '/quizzes/quiz_1',
    actor: { uid: 'teacher_1', email: 't1@school.edu', emailVerified: true, role: 'teacher' },
    payload: { timeLimitMinutes: -999 },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'isValidQuiz(incoming()) enforces timeLimitMinutes >= 0 && <= 180',
  },
  {
    id: 10,
    name: 'Blanket List Scraping of Quizzes',
    operation: 'list',
    path: '/quizzes',
    actor: { uid: 'student_1', email: 's1@school.edu', emailVerified: true, role: 'student' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'quizzes allow list enforces resource.data.teacherId == request.auth.uid',
  },
  {
    id: 11,
    name: 'Terminal State Tampering on Attempt',
    operation: 'update',
    path: '/attempts/att_1',
    actor: { uid: 'student_1', email: 's1@school.edu', emailVerified: true, role: 'student' },
    payload: { score: 30, percentage: 100 },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'attempts allow update: if false (terminal state locked)',
  },
  {
    id: 12,
    name: 'Forged Client Timestamp on Attempt Create',
    operation: 'create',
    path: '/attempts/att_forged',
    actor: { uid: 'student_1', email: 's1@school.edu', emailVerified: true, role: 'student' },
    payload: { submittedAt: '2020-01-01T00:00:00Z' },
    expected: 'PERMISSION_DENIED',
    enforcedBy: 'incoming().submittedAt == request.time',
  },
];
