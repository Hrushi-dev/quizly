package com.example.ui.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuestionKind
import com.example.model.QuizDocument
import com.example.model.QuizQuestion
import com.example.ui.components.BadgeTone
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCanvas
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlyTextField
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import com.example.util.formatClock
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuizRunnerScreen(
    quiz: QuizDocument,
    submitting: Boolean,
    submitError: String?,
    onExit: () -> Unit,
    onSubmit: (orderedQuestions: List<QuizQuestion>, answers: Map<String, String>, durationSeconds: Int) -> Unit
) {
    val palette = QuizlyTheme.palette
    val orderedQuestions = remember(quiz.id) {
        if (quiz.randomizeOrder) quiz.questions.shuffled() else quiz.questions
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<String, String>() }
    var showNavSheet by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }

    val startedAtMs = remember { System.currentTimeMillis() }
    val totalTimeSec = if (quiz.timeLimitMinutes > 0) quiz.timeLimitMinutes * 60 else null
    var remainingSec by remember { mutableStateOf(totalTimeSec) }
    var autoSubmitted by remember { mutableStateOf(false) }

    LaunchedEffect(totalTimeSec) {
        if (totalTimeSec == null) return@LaunchedEffect
        val deadline = startedAtMs + totalTimeSec * 1000L
        while (true) {
            val left = ((deadline - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
            remainingSec = left
            if (left <= 0 && !autoSubmitted) {
                autoSubmitted = true
                val elapsed = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
                onSubmit(orderedQuestions, answers.toMap(), elapsed)
                break
            }
            delay(500L)
        }
    }

    BackHandler {
        if (!submitting) showExitConfirm = true
    }

    val currentQuestion = orderedQuestions[currentIndex]
    val answeredCount = orderedQuestions.count { !answers[it.id].isNullOrBlank() }
    val unansweredCount = orderedQuestions.size - answeredCount
    val hasShortAnswers = orderedQuestions.any { it.kind == QuestionKind.SHORT_ANSWER }
    val isLast = currentIndex == orderedQuestions.lastIndex

    QuizlyCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Focused Assessment Header
            Surface(color = palette.bgSecondary) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { showExitConfirm = true },
                            enabled = !submitting,
                            modifier = Modifier
                                .defaultMinSize(48.dp, 48.dp)
                                .testTag("runner_exit_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Leave quiz", tint = palette.text)
                        }

                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = quiz.title,
                                fontSize = 11.sp,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Question ${currentIndex + 1} of ${orderedQuestions.size}",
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
                            remainingSec?.let { secs ->
                                val (bg, border, fg) = when {
                                    secs <= 20 -> Triple(palette.dangerSoft, palette.danger.copy(alpha = 0.35f), palette.danger)
                                    secs <= 60 -> Triple(palette.warningSoft, palette.warning.copy(alpha = 0.35f), palette.warning)
                                    else -> Triple(palette.surface, palette.border, palette.text)
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .border(1.dp, border, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = "Time remaining", tint = fg, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = formatClock(secs),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = fg
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.borderStrong),
                                onClick = { showNavSheet = true },
                                modifier = Modifier
                                    .defaultMinSize(44.dp, 44.dp)
                                    .testTag("runner_nav_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                                    Icon(Icons.Filled.GridView, contentDescription = "Open question navigator", tint = palette.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border)
                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / orderedQuestions.size },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = palette.accent,
                        trackColor = palette.track
                    )
                }
            }

            // Question Stage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 620.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!submitError.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.dangerSoft)
                                .border(1.dp, palette.danger.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Text(submitError, color = palette.danger, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    QuizlyCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
                        QuizlyBadge(
                            text = when (currentQuestion.kind) {
                                QuestionKind.MCQ -> "Multiple Choice"
                                QuestionKind.TRUE_FALSE -> "True or False"
                                QuestionKind.SHORT_ANSWER -> "Short Answer · AI Grading"
                            },
                            tone = BadgeTone.ACCENT
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = currentQuestion.prompt,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.text
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        when (currentQuestion.kind) {
                            QuestionKind.MCQ -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    currentQuestion.options.forEachIndexed { idx, opt ->
                                        val selected = answers[currentQuestion.id] == opt
                                        val letter = ('A' + idx).toString()
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 54.dp)
                                                .testTag("runner_mcq_$idx"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) palette.accentSoft else palette.bgSecondary,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.accent else palette.border
                                            ),
                                            onClick = { answers[currentQuestion.id] = opt }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (selected) palette.accent else palette.surface)
                                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (selected) {
                                                        Icon(Icons.Filled.Check, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(15.dp))
                                                    } else {
                                                        Text(letter, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.textSecondary)
                                                    }
                                                }
                                                Text(
                                                    text = opt,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.text
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            QuestionKind.TRUE_FALSE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    listOf("True", "False").forEach { choice ->
                                        val selected = answers[currentQuestion.id] == choice
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 68.dp)
                                                .testTag("runner_tf_$choice"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) palette.accent else palette.bgSecondary,
                                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                                            onClick = { answers[currentQuestion.id] = choice }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (selected) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(16.dp))
                                                }
                                                Text(
                                                    text = choice,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (selected) palette.accentInk else palette.text
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            QuestionKind.SHORT_ANSWER -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Write your response in your own words",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                    QuizlyTextField(
                                        value = answers[currentQuestion.id].orEmpty(),
                                        onValueChange = { if (it.length <= 800) answers[currentQuestion.id] = it },
                                        placeholder = "Type your answer here...",
                                        singleLine = false,
                                        minLines = 5,
                                        maxLines = 8,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.testTag("runner_short_answer")
                                    )
                                    Text(
                                        text = "Evaluated for conceptual accuracy by AI upon submission.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Footer Navigation
            Surface(color = palette.bgSecondary) {
                Column {
                    HorizontalDivider(color = palette.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuizlyButton(
                            onClick = { currentIndex = (currentIndex - 1).coerceAtLeast(0) },
                            variant = QuizlyButtonVariant.SECONDARY,
                            enabled = currentIndex > 0 && !submitting,
                            tag = "runner_prev_btn"
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Previous")
                        }

                        Text(
                            text = "$answeredCount/${orderedQuestions.size} answered",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = palette.textMuted
                        )

                        if (!isLast) {
                            QuizlyButton(
                                onClick = { currentIndex = (currentIndex + 1).coerceAtMost(orderedQuestions.lastIndex) },
                                variant = QuizlyButtonVariant.PRIMARY,
                                enabled = !submitting,
                                tag = "runner_next_btn"
                            ) {
                                Text("Next")
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            QuizlyButton(
                                onClick = { showSubmitConfirm = true },
                                variant = QuizlyButtonVariant.PRIMARY,
                                loading = submitting,
                                tag = "runner_submit_btn"
                            ) {
                                if (!submitting) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    when {
                                        submitting && hasShortAnswers -> "AI Grading..."
                                        submitting -> "Submitting..."
                                        else -> "Submit Quiz"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Submit Quiz?", color = palette.text) },
            text = {
                Text(
                    text = buildString {
                        append("You have answered $answeredCount of ${orderedQuestions.size} questions.")
                        if (unansweredCount > 0) {
                            append(" $unansweredCount ${if (unansweredCount == 1) "question is" else "questions are"} still unanswered.")
                        } else {
                            append(" Every question has a response.")
                        }
                    },
                    color = palette.textSecondary
                )
            },
            dismissButton = {
                QuizlyButton(
                    onClick = { showSubmitConfirm = false },
                    variant = QuizlyButtonVariant.SECONDARY,
                    minHeight = 42.dp
                ) { Text("Review") }
            },
            confirmButton = {
                QuizlyButton(
                    onClick = {
                        showSubmitConfirm = false
                        val elapsed = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
                        onSubmit(orderedQuestions, answers.toMap(), elapsed)
                    },
                    variant = QuizlyButtonVariant.PRIMARY,
                    loading = submitting,
                    minHeight = 42.dp,
                    tag = "runner_confirm_submit"
                ) { Text("Confirm Submit") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Leave Quiz?", color = palette.text) },
            text = {
                Text(
                    text = "Your current answers have not been submitted yet and will be lost if you exit.",
                    color = palette.textSecondary
                )
            },
            dismissButton = {
                QuizlyButton(
                    onClick = { showExitConfirm = false },
                    variant = QuizlyButtonVariant.SECONDARY,
                    minHeight = 42.dp
                ) { Text("Stay") }
            },
            confirmButton = {
                QuizlyButton(
                    onClick = {
                        showExitConfirm = false
                        onExit()
                    },
                    variant = QuizlyButtonVariant.DANGER,
                    minHeight = 42.dp,
                    tag = "runner_confirm_exit"
                ) { Text("Exit Quiz") }
            }
        )
    }

    if (showNavSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNavSheet = false },
            containerColor = palette.surfaceElevated
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Question Navigator", style = MaterialTheme.typography.titleLarge, color = palette.text)
                    Text("$answeredCount/${orderedQuestions.size} answered", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = palette.textMuted)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    orderedQuestions.forEachIndexed { idx, q ->
                        val isDone = !answers[q.id].isNullOrBlank()
                        val isCurrent = idx == currentIndex
                        val (bg, border, fg) = when {
                            isCurrent -> Triple(palette.accent, palette.accent, palette.accentInk)
                            isDone -> Triple(palette.successSoft, palette.success, palette.success)
                            else -> Triple(palette.bgSecondary, palette.border, palette.textSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(1.dp, border, RoundedCornerShape(10.dp))
                                .clickable {
                                    currentIndex = idx
                                    showNavSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = fg
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuizlyButton(
                        onClick = { showNavSheet = false },
                        variant = QuizlyButtonVariant.SECONDARY,
                        modifier = Modifier.weight(1f)
                    ) { Text("Continue") }
                    QuizlyButton(
                        onClick = {
                            showNavSheet = false
                            showSubmitConfirm = true
                        },
                        variant = QuizlyButtonVariant.PRIMARY,
                        enabled = !submitting,
                        modifier = Modifier.weight(1f)
                    ) { Text("Submit Quiz") }
                }
            }
        }
    }
}
