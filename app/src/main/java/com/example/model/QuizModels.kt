package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.serialization.Serializable

enum class UserRole(val wireValue: String, val label: String) {
    TEACHER("teacher", "Teacher"),
    STUDENT("student", "Student");

    companion object {
        fun fromWire(value: String?): UserRole =
            if (value.equals("teacher", ignoreCase = true)) TEACHER else STUDENT
    }
}

enum class QuizDifficulty(val wireValue: String, val label: String) {
    EASY("easy", "Easy"),
    MEDIUM("medium", "Medium"),
    HARD("hard", "Hard");

    companion object {
        fun fromWire(value: String?): QuizDifficulty =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class QuestionKind(val wireValue: String, val label: String) {
    MCQ("mcq", "Multiple Choice"),
    TRUE_FALSE("true_false", "True / False"),
    SHORT_ANSWER("short_answer", "Short Answer");

    companion object {
        fun fromWire(value: String?): QuestionKind =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: MCQ
    }
}

enum class QuizQuestionTypeFilter(val wireValue: String, val label: String) {
    MCQ("mcq", "Multiple Choice"),
    TRUE_FALSE("true_false", "True / False"),
    SHORT_ANSWER("short_answer", "Short Answer"),
    MIXED("mixed", "Mixed");

    companion object {
        fun fromWire(value: String?): QuizQuestionTypeFilter =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: MCQ
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoURL: String = "",
    val role: String = UserRole.STUDENT.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole
        get() = UserRole.fromWire(role)
}

@Keep
@IgnoreExtraProperties
@Serializable
data class QuizQuestion(
    val id: String = "",
    val type: String = QuestionKind.MCQ.wireValue,
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val explanation: String = ""
) {
    val kind: QuestionKind
        get() = QuestionKind.fromWire(type)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "type" to type,
        "prompt" to prompt,
        "options" to options,
        "correctAnswer" to correctAnswer,
        "explanation" to explanation
    )
}

@Keep
@IgnoreExtraProperties
data class QuizDocument(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val title: String = "",
    val description: String = "",
    val joinCode: String = "",
    val sourceSummary: String = "",
    val difficulty: String = QuizDifficulty.MEDIUM.wireValue,
    val questionType: String = QuizQuestionTypeFilter.MCQ.wireValue,
    val timeLimitMinutes: Int = 10,
    val attemptLimit: Int = 0,
    val randomizeOrder: Boolean = false,
    @get:PropertyName("isPublished")
    @PropertyName("isPublished")
    val isPublished: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val difficultyEnum: QuizDifficulty
        get() = QuizDifficulty.fromWire(difficulty)

    val questionTypeEnum: QuizQuestionTypeFilter
        get() = QuizQuestionTypeFilter.fromWire(questionType)
}

@Keep
@IgnoreExtraProperties
data class JoinCodeDocument(
    val code: String = "",
    val quizId: String = "",
    val teacherId: String = "",
    val title: String = "",
    @get:PropertyName("isActive")
    @PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttemptAnswerRecord(
    val questionId: String = "",
    val prompt: String = "",
    val type: String = QuestionKind.MCQ.wireValue,
    val studentAnswer: String = "",
    val correctAnswer: String = "",
    @get:PropertyName("isCorrect")
    @PropertyName("isCorrect")
    val isCorrect: Boolean = false,
    val explanation: String = "",
    val aiFeedback: String = ""
) {
    val kind: QuestionKind
        get() = QuestionKind.fromWire(type)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "questionId" to questionId,
        "prompt" to prompt,
        "type" to type,
        "studentAnswer" to studentAnswer,
        "correctAnswer" to correctAnswer,
        "isCorrect" to isCorrect,
        "explanation" to explanation,
        "aiFeedback" to aiFeedback
    )
}

@Keep
@IgnoreExtraProperties
data class QuizAttemptDocument(
    @DocumentId val id: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val joinCode: String = "",
    val teacherId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 1,
    val percentage: Int = 0,
    val durationSeconds: Int = 0,
    val status: String = "completed",
    val answers: List<AttemptAnswerRecord> = emptyList(),
    @ServerTimestamp val submittedAt: Timestamp? = null
)

data class QuizDraft(
    val id: String? = null,
    val title: String,
    val description: String,
    val sourceSummary: String,
    val difficulty: QuizDifficulty,
    val questionType: QuizQuestionTypeFilter,
    val timeLimitMinutes: Int,
    val attemptLimit: Int,
    val randomizeOrder: Boolean,
    val isPublished: Boolean,
    val joinCode: String? = null,
    val questions: List<QuizQuestion>
)

@Serializable
data class GeneratedQuizPayload(
    val title: String = "",
    val description: String = "",
    val sourceSummary: String = "",
    val questions: List<QuizQuestion> = emptyList()
)

@Serializable
data class ShortAnswerGradeRequestItem(
    val questionId: String,
    val prompt: String,
    val correctAnswer: String,
    val explanation: String,
    val studentAnswer: String
)

@Serializable
data class ShortAnswerGradeResultItem(
    val questionId: String,
    val isCorrect: Boolean,
    val feedback: String
)

@Serializable
data class ShortAnswerGradeResponsePayload(
    val results: List<ShortAnswerGradeResultItem> = emptyList()
)
