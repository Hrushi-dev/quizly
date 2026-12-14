# QuizKit Firestore Security Specification

## 1. Data Invariants
1. **User Profile Ownership & Role Immutability**: A user profile at `/users/{userId}` can only be read (`get`), created, or updated by `request.auth.uid == userId` (or a verified Admin). Once chosen during onboarding, `role` (`teacher` | `student`), `uid`, `email`, and `createdAt` are immutable.
2. **Teacher-Only Quiz Authoring & Atomic Join Codes**: Only verified users with `/users/{uid}.role == 'teacher'` (or Admins) may create `/quizzes/{quizId}`. Creating a quiz must atomically create its paired `/joinCodes/{code}` index document in the same batch (`existsAfter`), and vice versa.
3. **Published Quiz Isolation**: Students may only `get` a specific quiz document when `isPublished == true`. Students can never `list` `/quizzes` or `/joinCodes` collections.
4. **Immutable Student Attempts**: An attempt at `/attempts/{attemptId}` must reference an existing published quiz whose `teacherId` matches `attempt.teacherId`, must set `studentId == request.auth.uid`, `status == 'completed'`, and `submittedAt == request.time`. Attempts are terminal and cannot be modified after submission.
5. **PII Isolation**: Emails in `/users/{userId}` are readable only by the owner or verified Admin. Student emails in `/attempts/{attemptId}` are readable only by that student, the owning quiz's teacher, or a verified Admin.

## 2. The "Dirty Dozen" Adversarial Payloads
1. **Shadow Field Injection on User Create**: Extra ghost field `isAdmin: true` in `/users/{uid}` -> MUST BE DENIED (`hasOnly`).
2. **Privilege Escalation on User Update**: Student attempting to update `role: "teacher"` on `/users/{uid}` -> MUST BE DENIED (`affectedKeys().hasOnly(['displayName', 'updatedAt'])` + `incoming().role == existing().role`).
3. **PII Cross-User Read**: Authenticated user B attempting `get /users/userA` -> MUST BE DENIED (`isOwner` check).
4. **Unverified Email Spoofing**: User matching admin email with `email_verified: false` attempting admin write -> MUST BE DENIED (`email_verified == true`).
5. **Student Creating Quiz**: User with `role: "student"` attempting `create /quizzes/q1` -> MUST BE DENIED (`isTeacher()` check).
6. **Quiz Ownership Spoofing**: Teacher A attempting `create /quizzes/q2` with `teacherId: "teacherB"` -> MUST BE DENIED (`teacherId == request.auth.uid`).
7. **Orphaned Quiz Without JoinCode**: Teacher creating `/quizzes/q3` without atomically creating `/joinCodes/{code}` -> MUST BE DENIED (`existsAfter` check).
8. **Resource Poisoning via Oversized ID / String**: Creating quiz with 1500-char `quizId` or 10KB `title` -> MUST BE DENIED (`isValidId` + `.size() <= 180`).
9. **Value Poisoning on Quiz Update**: Updating allowed key `timeLimitMinutes` with a string `"forever"` or `-5` -> MUST BE DENIED (`isValidQuiz(incoming())` runs on every update).
10. **Blanket List Scraping**: Student calling `list /quizzes` or `list /attempts` without matching `studentId == request.auth.uid` -> MUST BE DENIED (`resource.data` query enforcer).
11. **Attempt Tampering After Submission**: Student updating `score: 30` on completed `/attempts/{attemptId}` -> MUST BE DENIED (`allow update: if false;`).
12. **Client Timestamp Forgery**: Creating `/attempts/{attemptId}` with a forged past `submittedAt` timestamp instead of `serverTimestamp()` -> MUST BE DENIED (`incoming().submittedAt == request.time`).
