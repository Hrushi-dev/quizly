const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_uid_001";
const STUDENT_UID = "student_uid_002";
const OTHER_TEACHER_UID = "teacher_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function teacherAuthContext(uid = TEACHER_UID) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@school.edu`,
    email_verified: true,
  });
}

function studentAuthContext(uid = STUDENT_UID) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@student.edu`,
    email_verified: true,
  });
}

function sampleQuestion(id = "q_1") {
  return {
    id,
    type: "mcq",
    prompt: "Which organelle synthesizes most cellular ATP?",
    options: ["Mitochondrion", "Golgi apparatus", "Lysosome", "Ribosome"],
    correctAnswer: "Mitochondrion",
    explanation: "Oxidative phosphorylation takes place across the inner mitochondrial membrane.",
  };
}

function sampleQuizPayload(teacherId = TEACHER_UID, joinCode = "QZ84K2") {
  const now = new Date(Date.now() - 2000);
  return {
    teacherId,
    teacherName: "Prof. Ada Lovelace",
    title: "Cellular Respiration Quiz",
    description: "Core metabolic pathways and ATP synthesis.",
    joinCode,
    sourceSummary: "Glycolysis, Krebs cycle, and oxidative phosphorylation.",
    difficulty: "medium",
    questionType: "mcq",
    timeLimitMinutes: 15,
    attemptLimit: 1,
    randomizeOrder: true,
    isPublished: true,
    questions: [sampleQuestion()],
    createdAt: now,
    updatedAt: now,
  };
}

function sampleJoinCodePayload(quizId, teacherId = TEACHER_UID, code = "QZ84K2") {
  const now = new Date(Date.now() - 2000);
  return {
    code,
    quizId,
    teacherId,
    title: "Cellular Respiration Quiz",
    isActive: true,
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(TEACHER_UID).get());
  await assertFails(unauthDb.collection("quizzes").get());
  await assertFails(unauthDb.collection("joinCodes").doc("QZ84K2").get());
  await assertFails(unauthDb.collection("attempts").get());
});

test("UserProfile: owner can create and update displayName, cannot escalate role", async () => {
  const teacherDb = teacherAuthContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    teacherDb.collection("users").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      email: "teacher_uid_001@school.edu",
      displayName: "Prof. Ada",
      photoURL: "",
      role: "teacher",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Allowed partial update: displayName + updatedAt
  await assertSucceeds(
    teacherDb.collection("users").doc(TEACHER_UID).update({
      displayName: "Prof. Ada Lovelace",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Forbidden role mutation
  await assertFails(
    teacherDb.collection("users").doc(TEACHER_UID).update({
      role: "student",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read denied
  const studentDb = studentAuthContext().firestore();
  await assertFails(studentDb.collection("users").doc(TEACHER_UID).get());
});

test("Teacher atomic quiz + joinCode batch creation, update, and scoped queries", async () => {
  const teacherDb = teacherAuthContext().firestore();
  const studentDb = studentAuthContext().firestore();
  const now = new Date(Date.now() - 3000);

  await teacherDb.collection("users").doc(TEACHER_UID).set({
    uid: TEACHER_UID,
    email: "teacher_uid_001@school.edu",
    displayName: "Prof. Ada Lovelace",
    role: "teacher",
    createdAt: now,
    updatedAt: now,
  });

  await studentDb.collection("users").doc(STUDENT_UID).set({
    uid: STUDENT_UID,
    email: "student_uid_002@student.edu",
    displayName: "Alan Turing",
    role: "student",
    createdAt: now,
    updatedAt: now,
  });

  // Student cannot create a quiz
  const studentBatch = studentDb.batch();
  studentBatch.set(
    studentDb.collection("quizzes").doc("quiz_s1"),
    sampleQuizPayload(STUDENT_UID, "ST1234")
  );
  studentBatch.set(
    studentDb.collection("joinCodes").doc("ST1234"),
    sampleJoinCodePayload("quiz_s1", STUDENT_UID, "ST1234")
  );
  await assertFails(studentBatch.commit());

  // Teacher atomic batch create succeeds (no redundant "id" field in doc)
  const batch = teacherDb.batch();
  batch.set(
    teacherDb.collection("quizzes").doc("quiz_001"),
    sampleQuizPayload(TEACHER_UID, "QZ84K2")
  );
  batch.set(
    teacherDb.collection("joinCodes").doc("QZ84K2"),
    sampleJoinCodePayload("quiz_001", TEACHER_UID, "QZ84K2")
  );
  await assertSucceeds(batch.commit());

  // Teacher filtered list query succeeds; unfiltered list fails
  await assertSucceeds(
    teacherDb.collection("quizzes").where("teacherId", "==", TEACHER_UID).get()
  );
  await assertFails(teacherDb.collection("quizzes").get());

  // Student can look up joinCode and read published quiz, cannot list all quizzes
  await assertSucceeds(studentDb.collection("joinCodes").doc("QZ84K2").get());
  await assertSucceeds(studentDb.collection("quizzes").doc("quiz_001").get());
  await assertFails(studentDb.collection("quizzes").get());

  // Other teacher cannot update or delete this quiz
  const otherDb = teacherAuthContext(OTHER_TEACHER_UID).firestore();
  await assertFails(
    otherDb.collection("quizzes").doc("quiz_001").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner teacher partial update succeeds
  const editBatch = teacherDb.batch();
  editBatch.update(teacherDb.collection("quizzes").doc("quiz_001"), {
    title: "Updated Respiration Quiz",
    updatedAt: new Date(Date.now() - 500),
  });
  editBatch.update(teacherDb.collection("joinCodes").doc("QZ84K2"), {
    title: "Updated Respiration Quiz",
    isActive: true,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(editBatch.commit());
});

test("Student attempt submission is immutable and isolated to student & teacher", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await adminDb.collection("quizzes").doc("quiz_001").set(sampleQuizPayload(TEACHER_UID, "QZ84K2"));
    await adminDb.collection("joinCodes").doc("QZ84K2").set(sampleJoinCodePayload("quiz_001", TEACHER_UID, "QZ84K2"));
  });

  const studentDb = studentAuthContext().firestore();
  const teacherDb = teacherAuthContext().firestore();
  const otherStudentDb = studentAuthContext("student_other_999").firestore();

  const attemptPayload = {
    quizId: "quiz_001",
    quizTitle: "Cellular Respiration Quiz",
    joinCode: "QZ84K2",
    teacherId: TEACHER_UID,
    studentId: STUDENT_UID,
    studentName: "Alan Turing",
    studentEmail: "student_uid_002@student.edu",
    score: 1,
    totalQuestions: 1,
    percentage: 100,
    durationSeconds: 42,
    status: "completed",
    answers: [
      {
        questionId: "q_1",
        prompt: "Which organelle synthesizes most cellular ATP?",
        type: "mcq",
        studentAnswer: "Mitochondrion",
        correctAnswer: "Mitochondrion",
        isCorrect: true,
        explanation: "Oxidative phosphorylation takes place across the inner mitochondrial membrane.",
        aiFeedback: "",
      },
    ],
    submittedAt: new Date(Date.now() - 1000),
  };

  await assertSucceeds(
    studentDb.collection("attempts").doc("att_001").set(attemptPayload)
  );

  // Terminal state: updates are denied
  await assertFails(
    studentDb.collection("attempts").doc("att_001").update({ score: 0 })
  );

  // Student scoped query succeeds; other student denied
  await assertSucceeds(
    studentDb.collection("attempts").where("studentId", "==", STUDENT_UID).get()
  );
  await assertFails(otherStudentDb.collection("attempts").doc("att_001").get());

  // Teacher scoped query succeeds
  await assertSucceeds(
    teacherDb.collection("attempts").where("teacherId", "==", TEACHER_UID).get()
  );
});
