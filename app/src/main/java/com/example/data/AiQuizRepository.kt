package com.example.data

import android.util.Log
import com.example.model.GeneratedQuizPayload
import com.example.model.QuestionKind
import com.example.model.QuizDifficulty
import com.example.model.QuizQuestion
import com.example.model.QuizQuestionTypeFilter
import com.example.model.ShortAnswerGradeRequestItem
import com.example.model.ShortAnswerGradeResponsePayload
import com.example.model.ShortAnswerGradeResultItem
import com.example.util.ExtractedLectureSource
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlin.random.Random

private const val TAG = "AiQuizRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)
private val TRAILING_PUNCT_REGEX = Regex("[.,!?;:'\"`]+$")
private val MULTI_SPACE_REGEX = Regex("\\s+")

class AiQuizRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        coerceInputValues = true
    }

    private val questionSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(listOf("mcq", "true_false", "short_answer")),
            "prompt" to Schema.string(),
            "options" to Schema.array(Schema.string()),
            "correctAnswer" to Schema.string(),
            "explanation" to Schema.string()
        )
    )

    private val quizGenerationSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "description" to Schema.string(),
            "sourceSummary" to Schema.string(),
            "questions" to Schema.array(questionSchema)
        )
    )

    private val gradeResponseSchema = Schema.obj(
        properties = mapOf(
            "results" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "questionId" to Schema.string(),
                        "isCorrect" to Schema.boolean(),
                        "feedback" to Schema.string()
                    )
                )
            )
        )
    )

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryQuizGenModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizGenerationSchema, maxTokens = 8192)
    }
    private val fallbackQuizGenModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizGenerationSchema, maxTokens = 8192)
    }

    private val primarySingleRegenModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, questionSchema, maxTokens = 4096)
    }
    private val fallbackSingleRegenModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, questionSchema, maxTokens = 4096)
    }

    private val primaryGraderModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, gradeResponseSchema, maxTokens = 4096)
    }
    private val fallbackGraderModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, gradeResponseSchema, maxTokens = 4096)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content
    ): String {
        val execute: suspend (GenerativeModel) -> String = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    buffer.append(text)
                }
            }
            buffer.toString().trim()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { execute(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { execute(fallback) }
    }

    suspend fun generateQuizFromSource(
        extractedFile: ExtractedLectureSource?,
        notesText: String,
        questionCount: Int,
        difficulty: QuizDifficulty,
        questionType: QuizQuestionTypeFilter
    ): Result<GeneratedQuizPayload> {
        val safeCount = questionCount.coerceIn(5, 30)
        val trimmedNotes = notesText.trim()

        if (extractedFile == null && trimmedNotes.length < 30) {
            return Result.failure(
                IllegalArgumentException(
                    "Please upload a PDF/PPT/PPTX lecture file or paste at least 30 characters of lecture notes."
                )
            )
        }

        val typeInstruction = when (questionType) {
            QuizQuestionTypeFilter.MCQ ->
                "Every question MUST be type \"mcq\" with exactly 4 distinct options, and \"correctAnswer\" MUST match one of those options verbatim."
            QuizQuestionTypeFilter.TRUE_FALSE ->
                "Every question MUST be type \"true_false\" with options [\"True\", \"False\"] and \"correctAnswer\" set to either \"True\" or \"False\"."
            QuizQuestionTypeFilter.SHORT_ANSWER ->
                "Every question MUST be type \"short_answer\" with an empty options array [] and a concise, accurate model answer in \"correctAnswer\"."
            QuizQuestionTypeFilter.MIXED ->
                "Create a balanced mix of \"mcq\" (4 options), \"true_false\" (options [\"True\", \"False\"]), and \"short_answer\" (options []) questions."
        }

        val promptInstructions = """
            You are an expert university instructor and assessment designer.
            Analyze the provided lecture material and generate a high-quality quiz of EXACTLY $safeCount questions.
            Difficulty level: ${difficulty.label.uppercase()}.
            Question type rule: $typeInstruction

            Requirements:
            - Base every question strictly on concepts, definitions, processes, or insights in the lecture material.
            - Test genuine comprehension and application (avoid trivial slide-number questions).
            - For each question, write a crisp 1-sentence "explanation" explaining why the correct answer is right.
            - Provide a concise quiz "title" (max 90 chars), a 1-sentence "description" (max 220 chars), and a compact "sourceSummary" (450-900 chars summarizing key lecture facts so individual questions can be regenerated later).
        """.trimIndent()

        val promptContent = content {
            when (extractedFile) {
                is ExtractedLectureSource.PdfDocument -> {
                    inlineData(bytes = extractedFile.bytes, mimeType = "application/pdf")
                    if (trimmedNotes.isNotEmpty()) {
                        text("Additional Teacher Notes:\n${trimmedNotes.take(15_000)}")
                    }
                    text(promptInstructions)
                }
                is ExtractedLectureSource.ExtractedPresentationText -> {
                    text(
                        buildString {
                            append("Lecture Presentation Content (${extractedFile.fileName}):\n\n")
                            append(extractedFile.slideText)
                            if (trimmedNotes.isNotEmpty()) {
                                append("\n\nAdditional Teacher Notes:\n")
                                append(trimmedNotes.take(15_000))
                            }
                            append("\n\n")
                            append(promptInstructions)
                        }
                    )
                }
                null -> {
                    text("Lecture Notes:\n\n${trimmedNotes.take(50_000)}\n\n$promptInstructions")
                }
            }
        }

        return try {
            val rawJson = streamJsonWithFallback(
                primary = primaryQuizGenModel,
                fallback = fallbackQuizGenModel,
                promptContent = promptContent
            )
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty response."))
            }
            val parsed = json.decodeFromString<GeneratedQuizPayload>(rawJson)
            val fallbackKind = when (questionType) {
                QuizQuestionTypeFilter.TRUE_FALSE -> QuestionKind.TRUE_FALSE
                QuizQuestionTypeFilter.SHORT_ANSWER -> QuestionKind.SHORT_ANSWER
                else -> QuestionKind.MCQ
            }
            val sanitizedQuestions = parsed.questions.take(30).mapIndexed { idx, raw ->
                sanitizeGeneratedQuestion(raw, idx, fallbackKind)
            }
            if (sanitizedQuestions.isEmpty()) {
                return Result.failure(
                    IllegalStateException(
                        "The AI could not generate questions from this source. Please try again with richer lecture content."
                    )
                )
            }
            Result.success(
                GeneratedQuizPayload(
                    title = parsed.title.trim().take(160).ifBlank { "Generated Lecture Quiz" },
                    description = parsed.description.trim().take(500)
                        .ifBlank { "AI-generated assessment from lecture material." },
                    sourceSummary = parsed.sourceSummary.trim().ifBlank { trimmedNotes }.take(5500),
                    questions = sanitizedQuestions
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out", e)
            Result.failure(Exception("Quiz generation timed out. Please try again or reduce question count.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz generation failed", e)
            Result.failure(Exception(formatAiErrorMessage(e), e))
        }
    }

    suspend fun regenerateSingleQuestion(
        sourceSummary: String,
        title: String,
        difficulty: QuizDifficulty,
        questionType: QuestionKind,
        existingPrompts: List<String>,
        currentQuestion: String
    ): Result<QuizQuestion> {
        val typeRule = when (questionType) {
            QuestionKind.MCQ ->
                "Return type \"mcq\" with 4 distinct options and \"correctAnswer\" matching one option verbatim."
            QuestionKind.TRUE_FALSE ->
                "Return type \"true_false\" with options [\"True\", \"False\"] and \"correctAnswer\" set to \"True\" or \"False\"."
            QuestionKind.SHORT_ANSWER ->
                "Return type \"short_answer\" with options [] and a concise model answer in \"correctAnswer\"."
        }

        val contextBlock = sourceSummary.trim().take(6000)
            .ifBlank { "Use the quiz topic and style from the existing questions." }
        val avoidList = existingPrompts.take(30).mapIndexed { i, p ->
            "${i + 1}. ${p.take(200)}"
        }.joinToString("\n")

        val prompt = """
            You are an expert educator replacing one quiz question.
            Quiz Title: ${title.take(180)}
            Difficulty: ${difficulty.label.uppercase()}
            $typeRule

            Lecture Context:
            $contextBlock

            Question being replaced (create a noticeably different, fresh question):
            ${currentQuestion.take(500)}

            Existing questions to avoid duplicating:
            $avoidList

            Return one brand-new question object with a clear 1-2 sentence explanation.
        """.trimIndent()

        return try {
            val rawJson = streamJsonWithFallback(
                primary = primarySingleRegenModel,
                fallback = fallbackSingleRegenModel,
                promptContent = content { text(prompt) }
            )
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty response."))
            }
            val parsed = json.decodeFromString<QuizQuestion>(rawJson)
            Result.success(
                sanitizeGeneratedQuestion(parsed, Random.nextInt(100, 999), questionType)
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Question regeneration timed out", e)
            Result.failure(Exception("Regeneration timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Question regeneration failed", e)
            Result.failure(Exception(formatAiErrorMessage(e), e))
        }
    }

    suspend fun gradeShortAnswersWithAI(
        items: List<ShortAnswerGradeRequestItem>
    ): Result<List<ShortAnswerGradeResultItem>> {
        if (items.isEmpty()) return Result.success(emptyList())

        val trimmed = items.take(30).map { item ->
            ShortAnswerGradeRequestItem(
                questionId = item.questionId.take(100),
                prompt = item.prompt.take(500),
                correctAnswer = item.correctAnswer.take(300),
                explanation = item.explanation.take(400),
                studentAnswer = item.studentAnswer.trim().take(800)
            )
        }

        val instantMap = mutableMapOf<String, ShortAnswerGradeResultItem>()
        val toGrade = mutableListOf<ShortAnswerGradeRequestItem>()

        for (item in trimmed) {
            when {
                item.studentAnswer.isEmpty() -> {
                    instantMap[item.questionId] = ShortAnswerGradeResultItem(
                        questionId = item.questionId,
                        isCorrect = false,
                        feedback = "No answer was submitted for this question."
                    )
                }
                normalizeShort(item.studentAnswer) == normalizeShort(item.correctAnswer) -> {
                    instantMap[item.questionId] = ShortAnswerGradeResultItem(
                        questionId = item.questionId,
                        isCorrect = true,
                        feedback = "Exact match with the expected concept."
                    )
                }
                else -> toGrade.add(item)
            }
        }

        if (toGrade.isEmpty()) {
            return Result.success(trimmed.map { instantMap.getValue(it.questionId) })
        }

        val serializedItems = json.encodeToString(toGrade)
        val prompt = """
            You are a fair academic grader evaluating student Short Answer quiz responses.
            Judge whether each student answer demonstrates correct conceptual understanding matching the model answer.
            - Accept valid paraphrases, synonyms, and concise equivalents.
            - Mark incorrect if it misses the core concept, is factually wrong, or is overly vague.
            - Provide brief, constructive 1-sentence "feedback" for each item (max 200 characters).

            Items to grade:
            $serializedItems
        """.trimIndent()

        return try {
            val rawJson = streamJsonWithFallback(
                primary = primaryGraderModel,
                fallback = fallbackGraderModel,
                promptContent = content { text(prompt) }
            )
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI grading returned an empty response."))
            }
            val parsed = json.decodeFromString<ShortAnswerGradeResponsePayload>(rawJson)
            val gradedMap = parsed.results.associate { r ->
                r.questionId to ShortAnswerGradeResultItem(
                    questionId = r.questionId,
                    isCorrect = r.isCorrect,
                    feedback = r.feedback.trim().take(260)
                )
            }
            val merged = trimmed.map { item ->
                instantMap[item.questionId]
                    ?: gradedMap[item.questionId]
                    ?: ShortAnswerGradeResultItem(
                        questionId = item.questionId,
                        isCorrect = false,
                        feedback = "Unable to grade response automatically."
                    )
            }
            Result.success(merged)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI grading timed out", e)
            Result.failure(Exception("AI grading timed out. Please try submitting again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI grading failed", e)
            Result.failure(Exception(formatAiErrorMessage(e), e))
        }
    }

    private fun normalizeShort(value: String): String =
        value.trim()
            .lowercase()
            .replace(TRAILING_PUNCT_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")

    private fun sanitizeGeneratedQuestion(
        raw: QuizQuestion,
        index: Int,
        fallbackKind: QuestionKind
    ): QuizQuestion {
        val kind = when (raw.type.lowercase()) {
            "mcq" -> QuestionKind.MCQ
            "true_false" -> QuestionKind.TRUE_FALSE
            "short_answer" -> QuestionKind.SHORT_ANSWER
            else -> fallbackKind
        }
        val prompt = raw.prompt.trim().take(500)
        val explanation = raw.explanation.trim().take(600)
            .ifBlank { "Review the lecture material for the underlying concept." }
        val generatedId = "q_${System.currentTimeMillis()}_${index + 1}"

        return when (kind) {
            QuestionKind.TRUE_FALSE -> {
                val correct = if (raw.correctAnswer.trim().lowercase().startsWith("f")) "False" else "True"
                QuizQuestion(
                    id = generatedId,
                    type = kind.wireValue,
                    prompt = prompt.ifBlank { "Statement ${index + 1}" },
                    options = listOf("True", "False"),
                    correctAnswer = correct,
                    explanation = explanation
                )
            }
            QuestionKind.SHORT_ANSWER -> {
                QuizQuestion(
                    id = generatedId,
                    type = kind.wireValue,
                    prompt = prompt.ifBlank { "Short answer question ${index + 1}" },
                    options = emptyList(),
                    correctAnswer = raw.correctAnswer.trim().take(300)
                        .ifBlank { "Key concept from the lecture." },
                    explanation = explanation
                )
            }
            QuestionKind.MCQ -> {
                var options = raw.options
                    .map { it.trim().take(220) }
                    .filter { it.isNotEmpty() }
                    .take(6)
                var correctAnswer = raw.correctAnswer.trim().take(220)
                if (options.size < 2) {
                    options = listOf(
                        correctAnswer.ifBlank { "Option A" },
                        "Option B",
                        "Option C",
                        "Option D"
                    )
                }
                if (correctAnswer.isBlank() || correctAnswer !in options) {
                    correctAnswer = options.firstOrNull { it.equals(correctAnswer, ignoreCase = true) }
                        ?: options.first()
                }
                QuizQuestion(
                    id = generatedId,
                    type = kind.wireValue,
                    prompt = prompt.ifBlank { "Question ${index + 1}" },
                    options = options,
                    correctAnswer = correctAnswer,
                    explanation = explanation
                )
            }
        }
    }

    private fun formatAiErrorMessage(e: Exception): String {
        val raw = e.message.orEmpty()
        return when {
            "403" in raw || "app check" in raw.lowercase() || "permission_denied" in raw.lowercase() ->
                "App Check or Firebase AI authorization failed. Please retry from an authorized build."
            "429" in raw || "quota" in raw.lowercase() || "resource_exhausted" in raw.lowercase() ->
                "Gemini rate limit reached. Please wait a moment and try again."
            else -> e.localizedMessage ?: "An unexpected AI generation error occurred."
        }
    }
}
