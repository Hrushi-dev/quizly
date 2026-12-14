package com.example.ui.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuizAttemptDocument
import com.example.ui.components.BadgeTone
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlySegmentedControl
import com.example.ui.components.ScoreRing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import com.example.util.formatShortDate

private enum class ResultFilter {
    ALL,
    MISSED,
    CORRECT
}

@Composable
fun QuizResultsScreen(
    attempt: QuizAttemptDocument,
    onBack: () -> Unit,
    backLabel: String = "Back"
) {
    BackHandler { onBack() }

    val palette = QuizlyTheme.palette
    var filter by remember { mutableStateOf(ResultFilter.ALL) }

    val wrongCount = (attempt.totalQuestions - attempt.score).coerceAtLeast(0)
    val mins = attempt.durationSeconds / 60
    val secs = attempt.durationSeconds % 60
    val submittedMs = attempt.submittedAt?.toDate()?.time ?: 0L

    val performanceTitle = when {
        attempt.percentage >= 90 -> "Excellent Mastery"
        attempt.percentage >= 75 -> "Strong Performance"
        attempt.percentage >= 50 -> "Solid Progress"
        else -> "Needs Review"
    }

    val filtered = remember(attempt.answers, filter) {
        attempt.answers.mapIndexed { idx, rec -> idx to rec }.filter { (_, rec) ->
            when (filter) {
                ResultFilter.ALL -> true
                ResultFilter.MISSED -> !rec.isCorrect
                ResultFilter.CORRECT -> rec.isCorrect
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        QuizlyButton(
            onClick = onBack,
            variant = QuizlyButtonVariant.SECONDARY,
            minHeight = 40.dp,
            tag = "results_back_btn"
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(backLabel)
        }

        // Score Summary Card
        QuizlyCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                ScoreRing(
                    percentage = attempt.percentage,
                    size = 112.dp,
                    label = "${attempt.score}/${attempt.totalQuestions}"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuizlyBadge(text = performanceTitle, tone = BadgeTone.ACCENT)
                    Text(
                        text = buildString {
                            append("Code ${attempt.joinCode}")
                            if (submittedMs > 0L) append(" · ${formatShortDate(submittedMs)}")
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = palette.textMuted
                    )
                    Text(
                        text = attempt.quizTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = palette.border)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    label = "Correct",
                    value = attempt.score.toString(),
                    valueColor = palette.success,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "Incorrect",
                    value = wrongCount.toString(),
                    valueColor = palette.danger,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "Time",
                    value = "%d:%02d".format(mins, secs),
                    valueColor = palette.text,
                    modifier = Modifier.weight(1f),
                    showClock = true
                )
            }
        }

        Text(
            text = "Question Review & AI Explanations",
            style = MaterialTheme.typography.titleMedium,
            color = palette.text
        )

        QuizlySegmentedControl(
            options = listOf(
                ResultFilter.ALL to "All (${attempt.totalQuestions})",
                ResultFilter.MISSED to "Missed ($wrongCount)",
                ResultFilter.CORRECT to "Correct (${attempt.score})"
            ),
            selected = filter,
            onSelect = { filter = it }
        )

        if (filtered.isEmpty()) {
            QuizlyCard(cornerRadius = 16.dp, contentPadding = PaddingValues(24.dp)) {
                Text(
                    text = if (filter == ResultFilter.MISSED) {
                        "Perfect score — no missed questions to review."
                    } else {
                        "No matching questions in this filter."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        } else {
            filtered.forEach { (idx, item) ->
                QuizlyCard(cornerRadius = 16.dp, contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "Q${idx + 1}. ${item.prompt}",
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 15.sp,
                            color = palette.text,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        QuizlyBadge(
                            text = if (item.isCorrect) "Correct" else "Incorrect",
                            tone = if (item.isCorrect) BadgeTone.SUCCESS else BadgeTone.DANGER,
                            leadingIcon = if (item.isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.bgSecondary)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text("Your Answer", fontSize = 11.sp, color = palette.textMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.studentAnswer.ifBlank { "(No answer submitted)" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (item.isCorrect) palette.success else palette.danger
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.bgSecondary)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text("Correct Answer", fontSize = 11.sp, color = palette.textMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.correctAnswer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.text
                                )
                            }
                        }
                    }

                    if (item.aiFeedback.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accentSoft)
                                .border(1.dp, palette.accentBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "AI Grading Feedback",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent
                                    )
                                }
                                Text(
                                    text = item.aiFeedback,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.text
                                )
                            }
                        }
                    }

                    if (item.explanation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = palette.border)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Explanation: ${item.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    showClock: Boolean = false
) {
    val palette = QuizlyTheme.palette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgSecondary)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Text(label, fontSize = 11.sp, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showClock) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = value,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = valueColor
                )
            }
        }
    }
}
