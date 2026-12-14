package com.example.ui.teacher

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuizAttemptDocument
import com.example.model.QuizDocument
import com.example.ui.components.BadgeTone
import com.example.ui.components.DashboardSkeleton
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlyEmptyState
import com.example.ui.components.ScoreRing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import com.example.util.CsvExporter
import com.example.util.formatInstantDateTime
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class ScoreBandInfo(
    val label: String,
    val count: Int,
    val color: Color
)

private data class QuestionMissMetric(
    val questionId: String,
    val index: Int,
    val prompt: String,
    val correctAnswer: String,
    val missedCount: Int,
    val totalCount: Int,
    val missRate: Int
)

private data class DailyTrendMetric(
    val dateKey: String,
    val label: String,
    val count: Int,
    val avgPct: Int
)

@Composable
fun QuizAnalyticsScreen(
    quiz: QuizDocument,
    attempts: List<QuizAttemptDocument>,
    loading: Boolean,
    onBack: (() -> Unit)? = null,
    onNotify: (String) -> Unit
) {
    val palette = QuizlyTheme.palette
    val context = LocalContext.current
    var expandedAttemptId by remember(quiz.id) { mutableStateOf<String?>(null) }

    val csvSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val csvText = CsvExporter.buildQuizAnalyticsCsv(quiz, attempts)
            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(csvText.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Cannot open output stream.")
        }.onSuccess {
            onNotify("Analytics CSV exported.")
        }.onFailure { err ->
            onNotify(err.localizedMessage ?: "Failed to export CSV.")
        }
    }

    val bands = remember(attempts, palette) {
        listOf(
            ScoreBandInfo("85–100%", attempts.count { it.percentage >= 85 }, palette.success),
            ScoreBandInfo("70–84%", attempts.count { it.percentage in 70..84 }, palette.accent),
            ScoreBandInfo("50–69%", attempts.count { it.percentage in 50..69 }, palette.warning),
            ScoreBandInfo("0–49%", attempts.count { it.percentage < 50 }, palette.danger)
        )
    }

    val summary = remember(attempts, quiz.questions) {
        if (attempts.isEmpty()) {
            null
        } else {
            val avgPct = (attempts.sumOf { it.percentage }.toDouble() / attempts.size).toInt()
            val highestPct = attempts.maxOf { it.percentage }
            val lowestPct = attempts.minOf { it.percentage }
            val uniqueStudents = attempts.map { it.studentId }.toSet().size
            val avgDurationSec = (attempts.sumOf { it.durationSeconds }.toDouble() / attempts.size).toInt()

            val missedQuestions = quiz.questions.mapIndexedNotNull { idx, q ->
                var total = 0
                var missed = 0
                attempts.forEach { att ->
                    val rec = att.answers.firstOrNull { it.questionId == q.id }
                    if (rec != null) {
                        total += 1
                        if (!rec.isCorrect) missed += 1
                    }
                }
                if (total == 0) null
                else QuestionMissMetric(
                    questionId = q.id,
                    index = idx + 1,
                    prompt = q.prompt,
                    correctAnswer = q.correctAnswer,
                    missedCount = missed,
                    totalCount = total,
                    missRate = ((missed.toDouble() / total.toDouble()) * 100.0).toInt()
                )
            }.sortedWith(compareByDescending<QuestionMissMetric> { it.missRate }.thenByDescending { it.missedCount })

            val keyFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            val labelFormatter = DateTimeFormatter.ofPattern("MMM d")
            val dayBuckets = linkedMapOf<String, Pair<String, MutableList<Int>>>()
            attempts.forEach { att ->
                val ms = att.submittedAt?.toDate()?.time ?: 0L
                if (ms > 0L) {
                    val zoned = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
                    val key = keyFormatter.format(zoned)
                    val label = labelFormatter.format(zoned)
                    val existing = dayBuckets[key]
                    if (existing != null) {
                        existing.second.add(att.percentage)
                    } else {
                        dayBuckets[key] = label to mutableListOf(att.percentage)
                    }
                }
            }

            val dailyTrend = dayBuckets.entries
                .sortedBy { it.key }
                .takeLast(7)
                .map { (key, info) ->
                    val scores = info.second
                    DailyTrendMetric(
                        dateKey = key,
                        label = info.first,
                        count = scores.size,
                        avgPct = (scores.sum().toDouble() / scores.size).toInt()
                    )
                }

            AnalyticsComputed(
                averagePct = avgPct,
                highestPct = highestPct,
                lowestPct = lowestPct,
                uniqueStudents = uniqueStudents,
                avgDurationSec = avgDurationSec,
                missedQuestions = missedQuestions,
                dailyTrend = dailyTrend
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                if (onBack != null) {
                    QuizlyButton(
                        onClick = onBack,
                        variant = QuizlyButtonVariant.SECONDARY,
                        minHeight = 36.dp,
                        horizontalPadding = 12.dp
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("All Quizzes", fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = quiz.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuizlyBadge(text = quiz.joinCode, tone = BadgeTone.ACCENT, isMono = true)
                    Text(
                        text = "${quiz.questions.size} questions · ${quiz.difficultyEnum.label}",
                        fontSize = 12.sp,
                        color = palette.textMuted
                    )
                }
            }

            QuizlyButton(
                onClick = {
                    if (attempts.isEmpty()) {
                        onNotify("No submissions to export yet.")
                    } else {
                        csvSaveLauncher.launch(CsvExporter.suggestedFileName(quiz))
                    }
                },
                variant = QuizlyButtonVariant.PRIMARY,
                enabled = attempts.isNotEmpty(),
                minHeight = 42.dp,
                horizontalPadding = 14.dp,
                tag = "analytics_export_csv_btn"
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Export CSV", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        HorizontalDivider(color = palette.border)

        when {
            loading -> DashboardSkeleton()
            summary == null -> {
                QuizlyEmptyState(
                    icon = Icons.Filled.BarChart,
                    title = "No student submissions yet",
                    description = "Share join code ${quiz.joinCode} with your class. Class averages, score distributions, and question-level insights will appear here once students submit."
                )
            }
            else -> {
                // Class Performance Overview
                QuizlyCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ScoreRing(
                            percentage = summary.averagePct,
                            size = 116.dp,
                            strokeWidth = 8.dp,
                            label = "Class Avg"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnalyticsMetricTile(
                                    label = "Submissions",
                                    value = "${attempts.size}",
                                    sub = "(${summary.uniqueStudents} ${if (summary.uniqueStudents == 1) "student" else "students"})",
                                    valueColor = palette.text,
                                    modifier = Modifier.weight(1f)
                                )
                                AnalyticsMetricTile(
                                    label = "Avg Duration",
                                    value = formatAnalyticsDuration(summary.avgDurationSec),
                                    valueColor = palette.text,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnalyticsMetricTile(
                                    label = "Highest Score",
                                    value = "${summary.highestPct}%",
                                    valueColor = palette.success,
                                    modifier = Modifier.weight(1f)
                                )
                                AnalyticsMetricTile(
                                    label = "Lowest Score",
                                    value = "${summary.lowestPct}%",
                                    valueColor = palette.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Score Distribution Card
                QuizlyCard(cornerRadius = 22.dp) {
                    Text("Score Distribution", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        bands.forEach { band ->
                            val pct = ((band.count.toDouble() / attempts.size.toDouble()) * 100.0).toInt()
                            val barFraction = if (band.count > 0) (pct.coerceAtLeast(6) / 100f) else 0f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = band.label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier.width(64.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.track)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(band.color)
                                    )
                                }
                                Text(
                                    text = band.count.toString(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = palette.text,
                                    modifier = Modifier.width(28.dp)
                                )
                            }
                        }
                    }
                }

                // Performance Over Time (>= 2 calendar days)
                if (summary.dailyTrend.size >= 2) {
                    QuizlyCard(cornerRadius = 22.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text("Performance Over Time", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            }
                            Text(
                                text = "${summary.dailyTrend.size} active days",
                                fontSize = 11.sp,
                                color = palette.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            summary.dailyTrend.forEach { day ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.bgSecondary)
                                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${day.avgPct}%",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.text
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.track)
                                            .padding(2.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(day.avgPct.coerceAtLeast(10) / 100f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.accent)
                                        )
                                    }
                                    Text(
                                        text = day.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Question-Level Insights
                if (summary.missedQuestions.isNotEmpty()) {
                    QuizlyCard(cornerRadius = 22.dp) {
                        Text("Question-Level Insights", style = MaterialTheme.typography.titleMedium, color = palette.text)
                        Text(
                            text = "Questions ranked by miss rate to highlight topics for review.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        summary.missedQuestions.take(8).forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 12.dp))
                            }
                            val barColor = when {
                                item.missRate >= 50 -> palette.danger
                                item.missRate > 0 -> palette.warning
                                else -> palette.success
                            }
                            val badgeTone = when {
                                item.missRate >= 50 -> BadgeTone.DANGER
                                item.missRate > 0 -> BadgeTone.WARNING
                                else -> BadgeTone.SUCCESS
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(fontFamily = JetBrainsMonoFamily, color = palette.textMuted)) {
                                                append("Q${item.index}. ")
                                            }
                                            append(item.prompt)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.text,
                                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                                    )
                                    QuizlyBadge(
                                        text = "${item.missRate}% missed",
                                        tone = badgeTone,
                                        isMono = true
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.track)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(item.missRate.coerceAtLeast(4) / 100f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(barColor)
                                    )
                                }
                                Text(
                                    text = buildAnnotatedString {
                                        append("${item.missedCount} of ${item.totalCount} missed · Correct: ")
                                        withStyle(SpanStyle(color = palette.text, fontWeight = FontWeight.Medium)) {
                                            append(item.correctAnswer)
                                        }
                                    },
                                    fontSize = 12.sp,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }

                // Individual Student Submissions
                QuizlyCard(cornerRadius = 22.dp) {
                    Text("Student Submissions", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Text(
                        text = "Expand any row to review individual answers and AI grading notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        attempts.forEach { attempt ->
                            val expanded = expandedAttemptId == attempt.id
                            val ms = attempt.submittedAt?.toDate()?.time ?: 0L
                            val dateStr = formatInstantDateTime(ms)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 58.dp)
                                        .clickable { expandedAttemptId = if (expanded) null else attempt.id }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = attempt.studentName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${attempt.studentEmail} · $dateStr · ${formatAnalyticsDuration(attempt.durationSeconds)}",
                                            fontSize = 11.sp,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${attempt.percentage}%",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = if (attempt.percentage >= 70) palette.success else palette.danger
                                            )
                                            Text(
                                                text = "${attempt.score}/${attempt.totalQuestions}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                color = palette.textMuted
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(palette.bgSecondary)
                                                .border(1.dp, palette.border, RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                                contentDescription = if (expanded) "Collapse" else "Expand",
                                                tint = palette.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                if (expanded) {
                                    HorizontalDivider(color = palette.border)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.bgSecondary)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        attempt.answers.forEachIndexed { idx, ans ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(palette.surface)
                                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Text(
                                                        text = buildAnnotatedString {
                                                            withStyle(SpanStyle(fontFamily = JetBrainsMonoFamily, color = palette.textMuted, fontSize = 12.sp)) {
                                                                append("Q${idx + 1}. ")
                                                            }
                                                            append(ans.prompt)
                                                        },
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = palette.text,
                                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                                    )
                                                    QuizlyBadge(
                                                        text = if (ans.isCorrect) "Correct" else "Missed",
                                                        tone = if (ans.isCorrect) BadgeTone.SUCCESS else BadgeTone.DANGER,
                                                        leadingIcon = if (ans.isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel
                                                    )
                                                }
                                                Text(
                                                    text = buildAnnotatedString {
                                                        append("Student answer: ")
                                                        withStyle(SpanStyle(color = palette.text, fontWeight = FontWeight.Medium)) {
                                                            append(ans.studentAnswer.ifBlank { "(Blank)" })
                                                        }
                                                    },
                                                    fontSize = 12.sp,
                                                    color = palette.textMuted
                                                )
                                                if (!ans.isCorrect) {
                                                    Text(
                                                        text = buildAnnotatedString {
                                                            append("Correct answer: ")
                                                            withStyle(SpanStyle(color = palette.text, fontWeight = FontWeight.Medium)) {
                                                                append(ans.correctAnswer)
                                                            }
                                                        },
                                                        fontSize = 12.sp,
                                                        color = palette.textMuted
                                                    )
                                                }
                                                if (ans.aiFeedback.isNotBlank()) {
                                                    Text(
                                                        text = "AI Grading Note: ${ans.aiFeedback}",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = palette.accent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class AnalyticsComputed(
    val averagePct: Int,
    val highestPct: Int,
    val lowestPct: Int,
    val uniqueStudents: Int,
    val avgDurationSec: Int,
    val missedQuestions: List<QuestionMissMetric>,
    val dailyTrend: List<DailyTrendMetric>
)

@Composable
private fun AnalyticsMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    sub: String? = null
) {
    val palette = QuizlyTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bgSecondary)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(text = label, fontSize = 12.sp, color = palette.textSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = valueColor
            )
            if (!sub.isNullOrBlank()) {
                Text(text = sub, fontSize = 11.sp, color = palette.textMuted)
            }
        }
    }
}

private fun formatAnalyticsDuration(sec: Int): String {
    val safe = sec.coerceAtLeast(0)
    return "${safe / 60}m ${safe % 60}s"
}
