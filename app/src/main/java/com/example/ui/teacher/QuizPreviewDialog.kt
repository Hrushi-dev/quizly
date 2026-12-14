package com.example.ui.teacher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.QuestionKind
import com.example.model.QuizQuestion
import com.example.ui.components.BadgeTone
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme

@Composable
fun QuizPreviewDialog(
    title: String,
    timeLimitMinutes: Int,
    questions: List<QuizQuestion>,
    onDismiss: () -> Unit
) {
    if (questions.isEmpty()) return

    val palette = QuizlyTheme.palette
    var index by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<String, String>() }

    val safeIdx = index.coerceIn(0, questions.lastIndex)
    val q = questions[safeIdx]
    val chosen = selectedAnswers[q.id]
    val progress by animateFloatAsState(
        targetValue = (safeIdx + 1).toFloat() / questions.size.toFloat(),
        label = "PreviewProgress"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 640.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderStrong),
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Quiz Preview",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.text
                        )
                        Text(
                            text = title.ifBlank { "Untitled Quiz" },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.bgSecondary)
                            .testTag("preview_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview",
                            tint = palette.text
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Meta Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgSecondary)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Question ${safeIdx + 1} of ${questions.size}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.text
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuizlyBadge(
                                text = q.kind.label,
                                tone = BadgeTone.NEUTRAL
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (timeLimitMinutes > 0) "${timeLimitMinutes}m" else "Untimed",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }

                    // Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.track)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accent)
                        )
                    }

                    // Question Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.bgSecondary)
                            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = q.prompt.ifBlank { "(No prompt entered yet)" },
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 17.sp,
                            color = palette.text
                        )

                        when (q.kind) {
                            QuestionKind.MCQ -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    q.options.forEachIndexed { optIdx, opt ->
                                        val isSelected = chosen == opt
                                        val isCorrect = opt.trim() == q.correctAnswer.trim()
                                        val showFeedback = chosen != null

                                        val borderColor = when {
                                            showFeedback && isCorrect -> palette.success
                                            showFeedback && isSelected && !isCorrect -> palette.danger
                                            else -> palette.border
                                        }
                                        val bgColor = when {
                                            showFeedback && isCorrect -> palette.successSoft
                                            showFeedback && isSelected && !isCorrect -> palette.dangerSoft
                                            else -> palette.surface
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bgColor)
                                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                                .clickable { selectedAnswers[q.id] = opt }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(palette.bgSecondary)
                                                        .border(1.dp, palette.border, RoundedCornerShape(7.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = ('A' + optIdx).toString(),
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                                Text(
                                                    text = opt,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.text
                                                )
                                            }
                                            if (showFeedback && isCorrect) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Correct",
                                                    tint = palette.success,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else if (showFeedback && isSelected && !isCorrect) {
                                                Icon(
                                                    imageVector = Icons.Filled.Cancel,
                                                    contentDescription = "Incorrect",
                                                    tint = palette.danger,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            QuestionKind.TRUE_FALSE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    listOf("True", "False").forEach { choice ->
                                        val isSelected = chosen == choice
                                        val isCorrect = choice == q.correctAnswer
                                        val showFeedback = chosen != null

                                        val borderColor = when {
                                            showFeedback && isCorrect -> palette.success
                                            showFeedback && isSelected && !isCorrect -> palette.danger
                                            else -> palette.border
                                        }
                                        val bgColor = when {
                                            showFeedback && isCorrect -> palette.successSoft
                                            showFeedback && isSelected && !isCorrect -> palette.dangerSoft
                                            else -> palette.surface
                                        }
                                        val textColor = when {
                                            showFeedback && isCorrect -> palette.success
                                            showFeedback && isSelected && !isCorrect -> palette.danger
                                            else -> palette.text
                                        }

                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 52.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bgColor)
                                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                                .clickable { selectedAnswers[q.id] = choice },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = textColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = choice,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = textColor
                                            )
                                        }
                                    }
                                }
                            }

                            QuestionKind.SHORT_ANSWER -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surface)
                                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Students type a short written answer (AI semantically grades against the reference answer below):",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = buildAnnotatedString {
                                            append("Model Answer: ")
                                            withStyle(SpanStyle(color = palette.accent, fontWeight = FontWeight.SemiBold)) {
                                                append(q.correctAnswer.ifBlank { "(Not set)" })
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.text
                                    )
                                }
                            }
                        }

                        if (q.explanation.isNotBlank()) {
                            HorizontalDivider(color = palette.border)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = palette.text)) {
                                            append("AI Explanation: ")
                                        }
                                        append(q.explanation)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }

                    // Footer Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuizlyButton(
                            onClick = { index = (safeIdx - 1).coerceAtLeast(0) },
                            variant = QuizlyButtonVariant.SECONDARY,
                            enabled = safeIdx > 0,
                            minHeight = 42.dp,
                            tag = "preview_prev_btn"
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Previous")
                        }

                        QuizlyButton(
                            onClick = { index = (safeIdx + 1).coerceAtMost(questions.lastIndex) },
                            variant = QuizlyButtonVariant.SECONDARY,
                            enabled = safeIdx < questions.lastIndex,
                            minHeight = 42.dp,
                            tag = "preview_next_btn"
                        ) {
                            Text("Next")
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
