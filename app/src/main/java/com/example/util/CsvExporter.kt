package com.example.util

import com.example.model.QuizAttemptDocument
import com.example.model.QuizDocument
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object CsvExporter {
    fun buildQuizAnalyticsCsv(
        quiz: QuizDocument,
        attempts: List<QuizAttemptDocument>
    ): String {
        val headers = buildList {
            add("Student Name")
            add("Student Email")
            add("Score")
            add("Total Questions")
            add("Percentage (%)")
            add("Duration (sec)")
            add("Submitted At")
            quiz.questions.indices.forEach { idx -> add("Q${idx + 1} Correct") }
        }

        val rows = attempts.map { attempt ->
            val answerMap = attempt.answers.associateBy { it.questionId }
            val submittedIso = attempt.submittedAt?.toDate()?.toInstant()
                ?.let { DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC).format(it) }
                ?: ""

            buildList {
                add(attempt.studentName)
                add(attempt.studentEmail)
                add(attempt.score)
                add(attempt.totalQuestions)
                add(attempt.percentage)
                add(attempt.durationSeconds)
                add(submittedIso)
                quiz.questions.forEach { q ->
                    val rec = answerMap[q.id]
                    add(if (rec == null) "N/A" else if (rec.isCorrect) "Correct" else "Missed")
                }
            }
        }

        val lines = buildList {
            add(headers.joinToString(",") { escapeCsvCell(it) })
            rows.forEach { row ->
                add(row.joinToString(",") { escapeCsvCell(it) })
            }
        }
        return lines.joinToString("\r\n")
    }

    fun suggestedFileName(quiz: QuizDocument): String {
        val slug = quiz.title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(40)
            .ifBlank { "quiz" }
        return "$slug-${quiz.joinCode}-analytics.csv"
    }

    private fun escapeCsvCell(value: Any?): String {
        val str = value?.toString().orEmpty()
        return if (str.any { it == '"' || it == ',' || it == '\n' || it == '\r' }) {
            "\"${str.replace("\"", "\"\"")}\""
        } else {
            str
        }
    }
}

fun formatInstantDateTime(millis: Long): String {
    if (millis <= 0L) return "Just now"
    val instant = Instant.ofEpochMilli(millis)
    val zoned = instant.atZone(java.time.ZoneId.systemDefault())
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a")
    return formatter.format(zoned)
}

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "Recent"
    val instant = Instant.ofEpochMilli(millis)
    val zoned = instant.atZone(java.time.ZoneId.systemDefault())
    return DateTimeFormatter.ofPattern("MMM d").format(zoned)
}

fun formatClock(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
