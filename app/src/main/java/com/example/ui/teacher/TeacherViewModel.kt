package com.example.ui.teacher

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiQuizRepository
import com.example.data.QuizRepository
import com.example.model.QuestionKind
import com.example.model.QuizAttemptDocument
import com.example.model.QuizDifficulty
import com.example.model.QuizDocument
import com.example.model.QuizDraft
import com.example.model.QuizQuestion
import com.example.model.QuizQuestionTypeFilter
import com.example.model.UserProfile
import com.example.util.QuizFileExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TeacherUiState(
    val quizzes: List<QuizDocument> = emptyList(),
    val allAttempts: List<QuizAttemptDocument> = emptyList(),
    val loadingQuizzes: Boolean = true,
    val loadingAttempts: Boolean = true,
    val workspaceError: String? = null,
    val savingQuiz: Boolean = false,
    val deletingQuiz: Boolean = false,
    val editingDraft: QuizDraft? = null,
    val analyticsQuizId: String? = null
)

class TeacherViewModel(
    private val profile: UserProfile,
    private val quizRepository: QuizRepository,
    private val aiQuizRepository: AiQuizRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeacherUiState())
    val uiState: StateFlow<TeacherUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            quizRepository.observeTeacherQuizzes(profile.uid).collect { res ->
                res.fold(
                    onSuccess = { list ->
                        _uiState.update { state ->
                            val currentAnalyticsId = state.analyticsQuizId
                            val validAnalyticsId = if (currentAnalyticsId != null && list.any { it.id == currentAnalyticsId }) {
                                currentAnalyticsId
                            } else {
                                list.firstOrNull()?.id
                            }
                            state.copy(
                                quizzes = list,
                                loadingQuizzes = false,
                                workspaceError = null,
                                analyticsQuizId = validAnalyticsId
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                loadingQuizzes = false,
                                workspaceError = err.localizedMessage ?: "Could not load quizzes."
                            )
                        }
                    }
                )
            }
        }

        viewModelScope.launch {
            quizRepository.observeTeacherAttempts(profile.uid).collect { res ->
                res.fold(
                    onSuccess = { list ->
                        _uiState.update {
                            it.copy(
                                allAttempts = list,
                                loadingAttempts = false
                            )
                        }
                    },
                    onFailure = {
                        _uiState.update { it.copy(loadingAttempts = false) }
                    }
                )
            }
        }
    }

    suspend fun generateQuizDraft(
        context: Context,
        fileUri: Uri?,
        notesText: String,
        questionCount: Int,
        difficulty: QuizDifficulty,
        questionType: QuizQuestionTypeFilter
    ): Result<QuizDraft> {
        return try {
            val extracted = if (fileUri != null) {
                withContext(Dispatchers.IO) {
                    QuizFileExtractor.extractFromUri(context.applicationContext, fileUri)
                }
            } else {
                null
            }

            val result = aiQuizRepository.generateQuizFromSource(
                extractedFile = extracted,
                notesText = notesText,
                questionCount = questionCount,
                difficulty = difficulty,
                questionType = questionType
            )

            result.map { payload ->
                QuizDraft(
                    title = payload.title,
                    description = payload.description,
                    sourceSummary = payload.sourceSummary,
                    difficulty = difficulty,
                    questionType = questionType,
                    timeLimitMinutes = 15,
                    attemptLimit = 1,
                    randomizeOrder = true,
                    isPublished = false,
                    questions = payload.questions
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun regenerateSingleQuestion(
        draft: QuizDraft,
        question: QuizQuestion
    ): Result<QuizQuestion> {
        return aiQuizRepository.regenerateSingleQuestion(
            sourceSummary = draft.sourceSummary,
            title = draft.title,
            difficulty = draft.difficulty,
            questionType = question.kind,
            existingPrompts = draft.questions.filter { it.id != question.id }.map { it.prompt },
            currentQuestion = question.prompt
        )
    }

    fun startNewQuizGenerator() {
        _uiState.update { it.copy(editingDraft = null) }
    }

    fun setEditingDraft(draft: QuizDraft?) {
        _uiState.update { it.copy(editingDraft = draft) }
    }

    fun openQuizForEdit(quiz: QuizDocument) {
        _uiState.update {
            it.copy(
                editingDraft = QuizDraft(
                    id = quiz.id,
                    title = quiz.title,
                    description = quiz.description,
                    sourceSummary = quiz.sourceSummary,
                    difficulty = quiz.difficultyEnum,
                    questionType = quiz.questionTypeEnum,
                    timeLimitMinutes = quiz.timeLimitMinutes,
                    attemptLimit = quiz.attemptLimit,
                    randomizeOrder = quiz.randomizeOrder,
                    isPublished = quiz.isPublished,
                    joinCode = quiz.joinCode,
                    questions = quiz.questions
                )
            )
        }
    }

    fun saveQuiz(
        draft: QuizDraft,
        publish: Boolean,
        onComplete: (Result<QuizDocument>) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(savingQuiz = true) }
            val result = quizRepository.saveQuizWithJoinCode(
                teacher = profile,
                draft = draft.copy(isPublished = publish)
            )
            result.onSuccess { saved ->
                _uiState.update { state ->
                    val updatedList = listOf(saved) + state.quizzes.filter { it.id != saved.id }
                    state.copy(
                        quizzes = updatedList,
                        savingQuiz = false,
                        editingDraft = null,
                        analyticsQuizId = state.analyticsQuizId ?: saved.id
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(savingQuiz = false) }
            }
            onComplete(result)
        }
    }

    fun deleteQuiz(
        quiz: QuizDocument,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(deletingQuiz = true) }
            val result = quizRepository.deleteQuizAndJoinCode(quiz)
            result.onSuccess {
                _uiState.update { state ->
                    val remainingQuizzes = state.quizzes.filter { it.id != quiz.id }
                    val remainingAttempts = state.allAttempts.filter { it.quizId != quiz.id }
                    val nextAnalytics = if (state.analyticsQuizId == quiz.id) {
                        remainingQuizzes.firstOrNull()?.id
                    } else {
                        state.analyticsQuizId
                    }
                    state.copy(
                        quizzes = remainingQuizzes,
                        allAttempts = remainingAttempts,
                        analyticsQuizId = nextAnalytics,
                        deletingQuiz = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(deletingQuiz = false) }
            }
            onComplete(result)
        }
    }

    fun selectAnalyticsQuiz(quizId: String) {
        _uiState.update { it.copy(analyticsQuizId = quizId) }
    }

    fun attemptsForQuiz(quizId: String): List<QuizAttemptDocument> =
        _uiState.value.allAttempts.filter { it.quizId == quizId }

    class Factory(
        private val profile: UserProfile,
        private val quizRepository: QuizRepository,
        private val aiQuizRepository: AiQuizRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TeacherViewModel(profile, quizRepository, aiQuizRepository) as T
        }
    }
}
