package com.example.data

import android.content.Context
import com.example.firebase.OperationType
import com.example.firebase.logFirestoreError
import com.example.firebase.provideFirestore
import com.example.model.AttemptAnswerRecord
import com.example.model.JoinCodeDocument
import com.example.model.QuestionKind
import com.example.model.QuizAttemptDocument
import com.example.model.QuizDocument
import com.example.model.QuizDraft
import com.example.model.QuizQuestion
import com.example.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

private const val JOIN_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
private val SAFE_ID_REGEX = Regex("[^a-zA-Z0-9_-]")
private val VALID_JOIN_CODE_REGEX = Regex("[^A-Z0-9]")

data class QuizLookupResult(
    val quiz: QuizDocument,
    val joinCodeDoc: JoinCodeDocument
)

class QuizRepository(context: Context) {
    private val firestore: FirebaseFirestore = provideFirestore(context.applicationContext)

    fun generateJoinCode(): String = buildString(6) {
        repeat(6) {
            append(JOIN_CODE_ALPHABET[Random.nextInt(JOIN_CODE_ALPHABET.length)])
        }
    }

    fun generateSafeId(prefix: String): String {
        val rand = Random.nextInt(100_000, 999_999)
        return "${prefix}_${System.currentTimeMillis()}_$rand"
            .replace(SAFE_ID_REGEX, "")
            .take(64)
    }

    fun sanitizeQuestions(questions: List<QuizQuestion>): List<QuizQuestion> =
        questions.take(30).mapIndexed { idx, q ->
            val kind = q.kind
            val safeId = q.id.replace(SAFE_ID_REGEX, "").take(64).ifBlank { "q_${idx + 1}" }
            val safePrompt = q.prompt.trim().take(500).ifBlank { "Question ${idx + 1}" }
            val safeOptions = when (kind) {
                QuestionKind.TRUE_FALSE -> listOf("True", "False")
                QuestionKind.SHORT_ANSWER -> emptyList()
                QuestionKind.MCQ -> q.options.take(6)
                    .map { it.trim().take(220) }
                    .filter { it.isNotEmpty() }
            }
            val safeAnswer = q.correctAnswer.trim().take(300).ifBlank { "Answer" }
            val safeExplanation = q.explanation.trim().take(600)
                .ifBlank { "Review the lecture concepts." }

            QuizQuestion(
                id = safeId,
                type = kind.wireValue,
                prompt = safePrompt,
                options = safeOptions,
                correctAnswer = safeAnswer,
                explanation = safeExplanation
            )
        }

    private suspend fun allocateUniqueJoinCode(): String {
        repeat(8) {
            val candidate = generateJoinCode()
            val snap = firestore.collection("joinCodes").document(candidate).get().await()
            if (!snap.exists()) return candidate
        }
        return generateJoinCode()
    }

    fun observeTeacherQuizzes(teacherId: String): Flow<Result<List<QuizDocument>>> = callbackFlow {
        val registration = firestore.collection("quizzes")
            .whereEqualTo("teacherId", teacherId)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val msg = logFirestoreError(error, OperationType.LIST, "quizzes")
                    trySend(Result.failure(Exception(msg, error)))
                    return@addSnapshotListener
                }
                val rows = snapshot?.documents
                    ?.mapNotNull { it.toObject(QuizDocument::class.java) }
                    ?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(Result.success(rows))
            }
        awaitClose { registration.remove() }
    }

    fun observeTeacherAttempts(teacherId: String): Flow<Result<List<QuizAttemptDocument>>> = callbackFlow {
        val registration = firestore.collection("attempts")
            .whereEqualTo("teacherId", teacherId)
            .limit(200)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val msg = logFirestoreError(error, OperationType.LIST, "attempts")
                    trySend(Result.failure(Exception(msg, error)))
                    return@addSnapshotListener
                }
                val rows = snapshot?.documents
                    ?.mapNotNull { it.toObject(QuizAttemptDocument::class.java) }
                    ?.sortedByDescending { it.submittedAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(Result.success(rows))
            }
        awaitClose { registration.remove() }
    }

    fun observeStudentAttempts(studentId: String): Flow<Result<List<QuizAttemptDocument>>> = callbackFlow {
        val registration = firestore.collection("attempts")
            .whereEqualTo("studentId", studentId)
            .limit(60)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val msg = logFirestoreError(error, OperationType.LIST, "attempts")
                    trySend(Result.failure(Exception(msg, error)))
                    return@addSnapshotListener
                }
                val rows = snapshot?.documents
                    ?.mapNotNull { it.toObject(QuizAttemptDocument::class.java) }
                    ?.sortedByDescending { it.submittedAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(Result.success(rows))
            }
        awaitClose { registration.remove() }
    }

    suspend fun listTeacherQuizzes(teacherId: String): Result<List<QuizDocument>> = try {
        val snap = firestore.collection("quizzes")
            .whereEqualTo("teacherId", teacherId)
            .limit(50)
            .get()
            .await()
        val rows = snap.documents
            .mapNotNull { it.toObject(QuizDocument::class.java) }
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        Result.success(rows)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(logFirestoreError(e, OperationType.LIST, "quizzes"), e))
    }

    suspend fun listAllTeacherAttempts(teacherId: String): Result<List<QuizAttemptDocument>> = try {
        val snap = firestore.collection("attempts")
            .whereEqualTo("teacherId", teacherId)
            .limit(200)
            .get()
            .await()
        val rows = snap.documents
            .mapNotNull { it.toObject(QuizAttemptDocument::class.java) }
            .sortedByDescending { it.submittedAt?.toDate()?.time ?: 0L }
        Result.success(rows)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(logFirestoreError(e, OperationType.LIST, "attempts"), e))
    }

    suspend fun listQuizAttemptsForTeacher(
        teacherId: String,
        quizId: String
    ): Result<List<QuizAttemptDocument>> = listAllTeacherAttempts(teacherId).map { list ->
        list.filter { it.quizId == quizId }
    }

    suspend fun listStudentAttempts(studentId: String): Result<List<QuizAttemptDocument>> = try {
        val snap = firestore.collection("attempts")
            .whereEqualTo("studentId", studentId)
            .limit(60)
            .get()
            .await()
        val rows = snap.documents
            .mapNotNull { it.toObject(QuizAttemptDocument::class.java) }
            .sortedByDescending { it.submittedAt?.toDate()?.time ?: 0L }
        Result.success(rows)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(logFirestoreError(e, OperationType.LIST, "attempts"), e))
    }

    suspend fun saveQuizWithJoinCode(
        teacher: UserProfile,
        draft: QuizDraft
    ): Result<QuizDocument> {
        val isEditing = !draft.id.isNullOrBlank() && !draft.joinCode.isNullOrBlank()
        val quizId = draft.id?.takeIf { it.isNotBlank() } ?: generateSafeId("quiz")
        val path = "quizzes/$quizId"

        return try {
            val joinCode = if (isEditing) {
                draft.joinCode!!.uppercase()
            } else {
                allocateUniqueJoinCode()
            }

            val cleanQuestions = sanitizeQuestions(draft.questions)
            if (cleanQuestions.isEmpty()) {
                return Result.failure(IllegalArgumentException("A quiz must contain at least one question."))
            }

            val title = draft.title.trim().take(180).ifBlank { "Untitled Quiz" }
            val description = draft.description.trim().take(600)
            val sourceSummary = draft.sourceSummary.trim().take(6000)
            val timeLimitMinutes = draft.timeLimitMinutes.coerceIn(0, 180)
            val attemptLimit = draft.attemptLimit.coerceIn(0, 20)
            val teacherName = teacher.displayName.trim().take(100).ifBlank { "Educator" }

            val quizRef = firestore.collection("quizzes").document(quizId)
            val codeRef = firestore.collection("joinCodes").document(joinCode)
            val questionMaps = cleanQuestions.map { it.toFirestoreMap() }

            val batch = firestore.batch()
            if (isEditing) {
                batch.update(
                    quizRef,
                    mapOf(
                        "title" to title,
                        "description" to description,
                        "sourceSummary" to sourceSummary,
                        "difficulty" to draft.difficulty.wireValue,
                        "questionType" to draft.questionType.wireValue,
                        "timeLimitMinutes" to timeLimitMinutes,
                        "attemptLimit" to attemptLimit,
                        "randomizeOrder" to draft.randomizeOrder,
                        "isPublished" to draft.isPublished,
                        "questions" to questionMaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    codeRef,
                    mapOf(
                        "title" to title,
                        "isActive" to draft.isPublished,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    quizRef,
                    mapOf(
                        "teacherId" to teacher.uid,
                        "teacherName" to teacherName,
                        "title" to title,
                        "description" to description,
                        "joinCode" to joinCode,
                        "sourceSummary" to sourceSummary,
                        "difficulty" to draft.difficulty.wireValue,
                        "questionType" to draft.questionType.wireValue,
                        "timeLimitMinutes" to timeLimitMinutes,
                        "attemptLimit" to attemptLimit,
                        "randomizeOrder" to draft.randomizeOrder,
                        "isPublished" to draft.isPublished,
                        "questions" to questionMaps,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    codeRef,
                    mapOf(
                        "code" to joinCode,
                        "quizId" to quizId,
                        "teacherId" to teacher.uid,
                        "title" to title,
                        "isActive" to draft.isPublished,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            val now = Timestamp.now()
            Result.success(
                QuizDocument(
                    id = quizId,
                    teacherId = teacher.uid,
                    teacherName = teacherName,
                    title = title,
                    description = description,
                    joinCode = joinCode,
                    sourceSummary = sourceSummary,
                    difficulty = draft.difficulty.wireValue,
                    questionType = draft.questionType.wireValue,
                    timeLimitMinutes = timeLimitMinutes,
                    attemptLimit = attemptLimit,
                    randomizeOrder = draft.randomizeOrder,
                    isPublished = draft.isPublished,
                    questions = cleanQuestions,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (isEditing) OperationType.UPDATE else OperationType.CREATE
            Result.failure(Exception(logFirestoreError(e, op, path), e))
        }
    }

    suspend fun deleteQuizAndJoinCode(quiz: QuizDocument): Result<Unit> {
        val path = "quizzes/${quiz.id}"
        return try {
            val batch = firestore.batch()
            batch.delete(firestore.collection("quizzes").document(quiz.id))
            batch.delete(firestore.collection("joinCodes").document(quiz.joinCode))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(logFirestoreError(e, OperationType.DELETE, path), e))
        }
    }

    suspend fun lookupQuizByJoinCode(rawCode: String): Result<QuizLookupResult?> {
        val code = rawCode.trim().uppercase().replace(VALID_JOIN_CODE_REGEX, "")
        if (code.length != 6) return Result.success(null)

        val codePath = "joinCodes/$code"
        val joinCodeDoc = try {
            val snap = firestore.collection("joinCodes").document(code).get().await()
            if (!snap.exists()) return Result.success(null)
            snap.toObject(JoinCodeDocument::class.java) ?: return Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(Exception(logFirestoreError(e, OperationType.GET, codePath), e))
        }

        if (!joinCodeDoc.isActive) return Result.success(null)

        val quizPath = "quizzes/${joinCodeDoc.quizId}"
        return try {
            val quizSnap = firestore.collection("quizzes").document(joinCodeDoc.quizId).get().await()
            if (!quizSnap.exists()) return Result.success(null)
            val quiz = quizSnap.toObject(QuizDocument::class.java) ?: return Result.success(null)
            if (!quiz.isPublished) Result.success(null)
            else Result.success(QuizLookupResult(quiz = quiz, joinCodeDoc = joinCodeDoc))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(logFirestoreError(e, OperationType.GET, quizPath), e))
        }
    }

    suspend fun submitQuizAttempt(
        quiz: QuizDocument,
        student: UserProfile,
        answers: List<AttemptAnswerRecord>,
        durationSeconds: Int
    ): Result<QuizAttemptDocument> {
        val attemptId = generateSafeId("att")
        val path = "attempts/$attemptId"
        val cleanAnswers = answers.take(30).map { a ->
            AttemptAnswerRecord(
                questionId = a.questionId.take(64),
                prompt = a.prompt.take(500),
                type = a.type,
                studentAnswer = a.studentAnswer.take(800),
                correctAnswer = a.correctAnswer.take(300),
                isCorrect = a.isCorrect,
                explanation = a.explanation.take(600),
                aiFeedback = a.aiFeedback.take(300)
            )
        }

        if (cleanAnswers.isEmpty()) {
            return Result.failure(IllegalArgumentException("Cannot submit an empty quiz attempt."))
        }

        val totalQuestions = cleanAnswers.size.coerceIn(1, 30)
        val score = cleanAnswers.count { it.isCorrect }.coerceIn(0, totalQuestions)
        val percentage = ((score.toDouble() / totalQuestions.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val safeDuration = durationSeconds.coerceIn(0, 86400)
        val studentName = student.displayName.trim().take(100).ifBlank { "Student" }
        val studentEmail = student.email.trim().take(254)
        val quizTitle = quiz.title.trim().take(180).ifBlank { "Quiz" }

        val payload = mapOf(
            "quizId" to quiz.id,
            "quizTitle" to quizTitle,
            "joinCode" to quiz.joinCode,
            "teacherId" to quiz.teacherId,
            "studentId" to student.uid,
            "studentName" to studentName,
            "studentEmail" to studentEmail,
            "score" to score,
            "totalQuestions" to totalQuestions,
            "percentage" to percentage,
            "durationSeconds" to safeDuration,
            "status" to "completed",
            "answers" to cleanAnswers.map { it.toFirestoreMap() },
            "submittedAt" to FieldValue.serverTimestamp()
        )

        return try {
            firestore.collection("attempts").document(attemptId).set(payload).await()
            Result.success(
                QuizAttemptDocument(
                    id = attemptId,
                    quizId = quiz.id,
                    quizTitle = quizTitle,
                    joinCode = quiz.joinCode,
                    teacherId = quiz.teacherId,
                    studentId = student.uid,
                    studentName = studentName,
                    studentEmail = studentEmail,
                    score = score,
                    totalQuestions = totalQuestions,
                    percentage = percentage,
                    durationSeconds = safeDuration,
                    status = "completed",
                    answers = cleanAnswers,
                    submittedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(logFirestoreError(e, OperationType.CREATE, path), e))
        }
    }
}
