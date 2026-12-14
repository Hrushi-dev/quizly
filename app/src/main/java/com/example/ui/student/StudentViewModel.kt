package com.example.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiQuizRepository
import com.example.data.QuizRepository
import com.example.model.AttemptAnswerRecord
import com.example.model.QuestionKind
import com.example.model.QuizAttemptDocument
import com.example.model.QuizDocument
import com.example.model.ShortAnswerGradeRequestItem
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FoundQuizState(
    val quiz: QuizDocument,
    val priorAttempts: List<QuizAttemptDocument>
)

data class StudentUiState(
    val history: List<QuizAttemptDocument> = emptyList(),
    val loadingHistory: Boolean = true,
    val codeInput: String = "",
    val lookingUp: Boolean = false,
    val lookupError: String? = null,
    val foundQuiz: FoundQuizState? = null,
    val activeQuiz: QuizDocument? = null,
    val selectedAttempt: QuizAttemptDocument? = null,
    val submittingQuiz: Boolean = false,
    val submitError: String? = null
)

class StudentViewModel(
    private val studentProfile: UserProfile,
    private val quizRepository: QuizRepository,
    private val aiQuizRepository: AiQuizRepository,
    initialJoinCode: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StudentUiState(codeInput = initialJoinCode.orEmpty())
    )
    val uiState: StateFlow<StudentUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            quizRepository.observeStudentAttempts(studentProfile.uid).collect { result ->
                result.fold(
                    onSuccess = { list ->
                        _uiState.update { state ->
                            val updatedFound = state.foundQuiz?.let { found ->
                                found.copy(priorAttempts = list.filter { it.quizId == found.quiz.id })
                            }
                            state.copy(
                                history = list,
                                loadingHistory = false,
                                foundQuiz = updatedFound
                            )
                        }
                    },
                    onFailure = {
                        _uiState.update { it.copy(loadingHistory = false) }
                    }
                )
            }
        }
        if (!initialJoinCode.isNullOrBlank() && initialJoinCode.length == 6) {
            lookupJoinCode(initialJoinCode)
        }
    }

    fun onCodeInputChanged(raw: String, autoLookupOnSix: Boolean = true) {
        val clean = raw.uppercase().replace(Regex("[^A-Z0-9]"), "").take(6)
        val prev = _uiState.value.codeInput
        _uiState.update {
            it.copy(
                codeInput = clean,
                lookupError = null
            )
        }
        if (autoLookupOnSix && clean.length == 6 && clean != prev && !_uiState.value.lookingUp) {
            lookupJoinCode(clean)
        }
    }

    fun clearFoundAndCode() {
        _uiState.update {
            it.copy(codeInput = "", foundQuiz = null, lookupError = null)
        }
    }

    fun lookupJoinCode(rawCode: String = _uiState.value.codeInput, onConsumedJoinCode: (() -> Unit)? = null) {
        val clean = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(6)
        _uiState.update {
            it.copy(codeInput = clean, lookupError = null, foundQuiz = null)
        }
        if (clean.length != 6) {
            _uiState.update { it.copy(lookupError = "Enter a 6-character code.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(lookingUp = true, lookupError = null) }
            val result = quizRepository.lookupQuizByJoinCode(clean)
            result.fold(
                onSuccess = { match ->
                    if (match == null) {
                        _uiState.update {
                            it.copy(lookingUp = false, lookupError = "No active quiz found for that code.")
                        }
                    } else {
                        val prior = _uiState.value.history.filter { it.quizId == match.quiz.id }
                        _uiState.update {
                            it.copy(
                                lookingUp = false,
                                foundQuiz = FoundQuizState(quiz = match.quiz, priorAttempts = prior)
                            )
                        }
                        onConsumedJoinCode?.invoke()
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            lookingUp = false,
                            lookupError = err.localizedMessage ?: "Unable to look up quiz."
                        )
                    }
                }
            )
        }
    }

    fun startQuiz(quiz: QuizDocument) {
        _uiState.update {
            it.copy(activeQuiz = quiz, submitError = null, submittingQuiz = false)
        }
    }

    fun exitActiveQuiz() {
        _uiState.update { it.copy(activeQuiz = null, submitError = null, submittingQuiz = false) }
    }

    fun selectAttemptForReview(attempt: QuizAttemptDocument?) {
        _uiState.update { it.copy(selectedAttempt = attempt) }
    }

    fun submitQuizAnswers(
        quiz: QuizDocument,
        orderedQuestions: List<com.example.model.QuizQuestion>,
        answersMap: Map<String, String>,
        durationSeconds: Int,
        onCompleted: (QuizAttemptDocument) -> Unit
    ) {
        if (_uiState.value.submittingQuiz) return
        viewModelScope.launch {
            _uiState.update { it.copy(submittingQuiz = true, submitError = null) }
            try {
                val shortItems = orderedQuestions
                    .filter { it.kind == QuestionKind.SHORT_ANSWER }
                    .map { q ->
                        ShortAnswerGradeRequestItem(
                            questionId = q.id,
                            prompt = q.prompt,
                            correctAnswer = q.correctAnswer,
                            explanation = q.explanation,
                            studentAnswer = answersMap[q.id].orEmpty().trim()
                        )
                    }

                val aiGradeMap = mutableMapOf<String, Pair<Boolean, String>>()
                if (shortItems.isNotEmpty()) {
                    val gradeResult = aiQuizRepository.gradeShortAnswersWithAI(shortItems)
                    val gradedList = gradeResult.getOrElse { err ->
                        _uiState.update {
                            it.copy(
                                submittingQuiz = false,
                                submitError = err.localizedMessage ?: "AI short-answer grading failed."
                            )
                        }
                        return@launch
                    }
                    gradedList.forEach { res ->
                        aiGradeMap[res.questionId] = res.isCorrect to res.feedback
                    }
                }

                val records = orderedQuestions.map { q ->
                    val rawStudent = answersMap[q.id].orEmpty().trim()
                    if (q.kind == QuestionKind.SHORT_ANSWER) {
                        val graded = aiGradeMap[q.id]
                        AttemptAnswerRecord(
                            questionId = q.id,
                            prompt = q.prompt,
                            type = q.type,
                            studentAnswer = rawStudent,
                            correctAnswer = q.correctAnswer,
                            isCorrect = graded?.first ?: false,
                            explanation = q.explanation,
                            aiFeedback = graded?.second.orEmpty()
                        )
                    } else {
                        val isCorrect = rawStudent.equals(q.correctAnswer.trim(), ignoreCase = true)
                        AttemptAnswerRecord(
                            questionId = q.id,
                            prompt = q.prompt,
                            type = q.type,
                            studentAnswer = rawStudent,
                            correctAnswer = q.correctAnswer,
                            isCorrect = isCorrect,
                            explanation = q.explanation,
                            aiFeedback = ""
                        )
                    }
                }

                val savedResult = quizRepository.submitQuizAttempt(
                    quiz = quiz,
                    student = studentProfile,
                    answers = records,
                    durationSeconds = durationSeconds.coerceAtLeast(1)
                )

                savedResult.fold(
                    onSuccess = { attempt ->
                        _uiState.update { state ->
                            state.copy(
                                submittingQuiz = false,
                                activeQuiz = null,
                                foundQuiz = null,
                                codeInput = "",
                                selectedAttempt = attempt,
                                history = listOf(attempt) + state.history.filterNot { it.id == attempt.id }
                            )
                        }
                        onCompleted(attempt)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                submittingQuiz = false,
                                submitError = err.localizedMessage
                                    ?: "Could not submit your quiz. Please check your connection and try again."
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    class Factory(
        private val studentProfile: UserProfile,
        private val quizRepository: QuizRepository,
        private val aiQuizRepository: AiQuizRepository,
        private val initialJoinCode: String?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudentViewModel(
                studentProfile = studentProfile,
                quizRepository = quizRepository,
                aiQuizRepository = aiQuizRepository,
                initialJoinCode = initialJoinCode
            ) as T
        }
    }
}
