package com.example.ui.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UserProfile
import com.example.ui.components.BadgeTone
import com.example.ui.components.DashboardSkeleton
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlyEmptyState
import com.example.ui.components.ScoreRing
import com.example.ui.components.StudentWorkflowIllustration
import com.example.ui.layout.AppShell
import com.example.ui.layout.NavTabItem
import com.example.ui.settings.SettingsView
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import com.example.ui.theme.ThemePreference
import com.example.util.formatShortDate
import java.util.Calendar

private val STUDENT_TABS = listOf(
    NavTabItem("join", "Join Quiz", Icons.Filled.Home),
    NavTabItem("history", "History", Icons.Filled.History),
    NavTabItem("settings", "Settings", Icons.Filled.Settings)
)

private fun getTimeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
fun StudentDashboardScreen(
    profile: UserProfile,
    uiState: StudentUiState,
    isDark: Boolean,
    themePreference: ThemePreference,
    authBusy: Boolean,
    onChangeTheme: (ThemePreference) -> Unit,
    onToggleTheme: () -> Unit,
    onSaveDisplayName: suspend (String) -> Result<String>,
    onSignOut: () -> Unit,
    onCodeChanged: (String) -> Unit,
    onClearCode: () -> Unit,
    onLookupCode: (String) -> Unit,
    onStartQuiz: (com.example.model.QuizDocument) -> Unit,
    onExitRunner: () -> Unit,
    onSubmitQuiz: (com.example.model.QuizDocument, List<com.example.model.QuizQuestion>, Map<String, String>, Int, (com.example.model.QuizAttemptDocument) -> Unit) -> Unit,
    onSelectAttempt: (com.example.model.QuizAttemptDocument?) -> Unit,
    onNotify: (String) -> Unit
) {
    val activeQuiz = uiState.activeQuiz
    if (activeQuiz != null) {
        QuizRunnerScreen(
            quiz = activeQuiz,
            submitting = uiState.submittingQuiz,
            submitError = uiState.submitError,
            onExit = onExitRunner,
            onSubmit = { ordered, answers, secs ->
                onSubmitQuiz(activeQuiz, ordered, answers, secs) { savedAttempt ->
                    onNotify("Scored ${savedAttempt.percentage}%")
                }
            }
        )
        return
    }

    val palette = QuizlyTheme.palette
    var activeTab by rememberSaveable { mutableStateOf("join") }
    var codeFocused by remember { mutableStateOf(false) }

    val stats = remember(uiState.history) {
        if (uiState.history.isEmpty()) null
        else Triple(
            uiState.history.size,
            (uiState.history.sumOf { it.percentage } / uiState.history.size.toDouble()).toInt(),
            uiState.history.maxOf { it.percentage }
        )
    }

    val recentCodes = remember(uiState.history) {
        uiState.history.distinctBy { it.joinCode }.take(4)
    }

    val pageTitle = when {
        uiState.selectedAttempt != null -> "Quiz Results"
        activeTab == "history" -> "Quiz History"
        activeTab == "settings" -> "Settings"
        else -> null
    }

    AppShell(
        profile = profile,
        tabs = STUDENT_TABS,
        activeTab = activeTab,
        onSelectTab = { tab ->
            onSelectAttempt(null)
            activeTab = tab
        },
        greeting = if (uiState.selectedAttempt == null && activeTab == "join") getTimeGreeting() else null,
        title = pageTitle,
        isDark = isDark,
        onToggleTheme = onToggleTheme
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            val selectedAttempt = uiState.selectedAttempt
            if (selectedAttempt != null) {
                QuizResultsScreen(
                    attempt = selectedAttempt,
                    onBack = { onSelectAttempt(null) },
                    backLabel = "Back"
                )
            } else when (activeTab) {
                "join" -> {
                    // Student Arctic Blue Hero Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF16314A), Color(0xFF2E4F6B), Color(0xFF5F7F98))
                                )
                            )
                            .border(1.dp, Color(0xFFE8EFF3).copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Student Workspace",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFE8EFF3)
                                )
                            }
                            Text(
                                text = "Learn. Test. Improve.",
                                fontFamily = CormorantGaramondFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 28.sp,
                                color = Color(0xFFE8EFF3)
                            )
                            Text(
                                text = "Enter your teacher’s 6-character code to begin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE8EFF3).copy(alpha = 0.88f)
                            )
                        }
                    }

                    // Primary Action: Join Quiz Card
                    QuizlyCard(cornerRadius = 24.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Tag, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Text("Join Quiz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.text)
                            }
                            if (uiState.codeInput.isNotEmpty()) {
                                QuizlyButton(
                                    onClick = onClearCode,
                                    variant = QuizlyButtonVariant.GHOST,
                                    minHeight = 36.dp,
                                    horizontalPadding = 10.dp,
                                    tag = "student_clear_code"
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("Clear", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 6-slot Alphanumeric Join Code Box
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(6) { idx ->
                                    val ch = uiState.codeInput.getOrNull(idx)?.toString() ?: ""
                                    val isActiveSlot = codeFocused && (idx == uiState.codeInput.length || (uiState.codeInput.length == 6 && idx == 5))
                                    val (bg, border, fg) = when {
                                        isActiveSlot -> Triple(palette.accentSoft, palette.accent, palette.text)
                                        ch.isNotEmpty() -> Triple(palette.surfaceElevated, palette.borderStrong, palette.text)
                                        else -> Triple(palette.bgSecondary, palette.border, palette.textMuted)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(bg)
                                            .border(1.dp, border, RoundedCornerShape(16.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ch.ifEmpty { "·" },
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = fg
                                        )
                                    }
                                }
                            }

                            BasicTextField(
                                value = uiState.codeInput,
                                onValueChange = onCodeChanged,
                                singleLine = true,
                                cursorBrush = SolidColor(Color.Transparent),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = { onLookupCode(uiState.codeInput) }
                                ),
                                modifier = Modifier
                                    .matchParentSize()
                                    .alpha(0.01f)
                                    .onFocusChanged { codeFocused = it.isFocused }
                                    .testTag("student_join_code_input")
                            )
                        }

                        if (!uiState.lookupError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.dangerSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(uiState.lookupError, color = palette.danger, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        QuizlyButton(
                            onClick = { onLookupCode(uiState.codeInput) },
                            variant = QuizlyButtonVariant.PRIMARY,
                            loading = uiState.lookingUp,
                            enabled = uiState.codeInput.length == 6,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "student_find_quiz_btn"
                        ) {
                            Text(if (uiState.lookingUp) "Finding Quiz..." else "Find Quiz")
                            if (!uiState.lookingUp) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Found Quiz Confirmation Card
                    val found = uiState.foundQuiz
                    if (found != null) {
                        val remainingAttempts = if (found.quiz.attemptLimit > 0) {
                            (found.quiz.attemptLimit - found.priorAttempts.size).coerceAtLeast(0)
                        } else {
                            null
                        }

                        QuizlyCard(cornerRadius = 24.dp, borderColor = palette.accentBorder) {
                            QuizlyBadge(text = found.quiz.teacherName, tone = BadgeTone.ACCENT)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = found.quiz.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.text
                            )
                            if (found.quiz.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = found.quiz.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatPill(
                                    value = found.quiz.questions.size.toString(),
                                    label = "Questions",
                                    modifier = Modifier.weight(1f)
                                )
                                StatPill(
                                    value = if (found.quiz.timeLimitMinutes > 0) "${found.quiz.timeLimitMinutes}m" else "∞",
                                    label = "Timer",
                                    modifier = Modifier.weight(1f)
                                )
                                StatPill(
                                    value = remainingAttempts?.toString() ?: "∞",
                                    label = "Left",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (remainingAttempts == 0) {
                                found.priorAttempts.firstOrNull()?.let { latest ->
                                    QuizlyButton(
                                        onClick = { onSelectAttempt(latest) },
                                        variant = QuizlyButtonVariant.SECONDARY,
                                        modifier = Modifier.fillMaxWidth(),
                                        tag = "student_view_released_result"
                                    ) {
                                        Text("View Released Result (${latest.percentage}%)")
                                    }
                                }
                            } else {
                                QuizlyButton(
                                    onClick = { onStartQuiz(found.quiz) },
                                    variant = QuizlyButtonVariant.PRIMARY,
                                    modifier = Modifier.fillMaxWidth(),
                                    tag = "student_start_quiz_btn"
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Start Quiz", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Student Results Summary Card
                    if (stats != null) {
                        QuizlyCard(cornerRadius = 24.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                ScoreRing(
                                    percentage = stats.second,
                                    size = 96.dp,
                                    label = "Average"
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatPill(
                                        value = "${stats.third}%",
                                        label = "Best",
                                        valueColor = palette.success,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatPill(
                                        value = stats.first.toString(),
                                        label = "Completed",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // My Quizzes (Quick Reopen)
                    if (recentCodes.isNotEmpty() && found == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("My Quizzes", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                QuizlyButton(
                                    onClick = { activeTab = "history" },
                                    variant = QuizlyButtonVariant.GHOST,
                                    minHeight = 36.dp,
                                    horizontalPadding = 8.dp
                                ) {
                                    Text("Quiz History", fontSize = 12.sp)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            }

                            recentCodes.forEach { item ->
                                QuizlyCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.bgSecondary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.quizTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontSize = 14.sp,
                                                color = palette.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.joinCode} · ${item.percentage}%",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                color = palette.textMuted
                                            )
                                        }
                                        QuizlyButton(
                                            onClick = { onLookupCode(item.joinCode) },
                                            variant = QuizlyButtonVariant.SECONDARY,
                                            minHeight = 38.dp,
                                            horizontalPadding = 12.dp
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Text("Open", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "history" -> {
                    when {
                        uiState.loadingHistory -> DashboardSkeleton()
                        uiState.history.isEmpty() -> {
                            QuizlyEmptyState(
                                icon = Icons.Filled.History,
                                title = "No quiz history yet",
                                description = "Join a quiz using a 6-character code to view your results and AI feedback.",
                                actionLabel = "Join Quiz",
                                onAction = { activeTab = "join" }
                            )
                        }
                        else -> {
                            uiState.history.forEach { att ->
                                val ms = att.submittedAt?.toDate()?.time ?: 0L
                                val dateLabel = if (ms > 0L) formatShortDate(ms) else "Today"
                                val mins = att.durationSeconds / 60
                                val secs = att.durationSeconds % 60

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_history_${att.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.border),
                                    onClick = { onSelectAttempt(att) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                            Text(
                                                text = att.quizTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontSize = 15.sp,
                                                color = palette.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(dateLabel, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = palette.textMuted)
                                                Text("·", color = palette.textMuted, fontSize = 11.sp)
                                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(12.dp))
                                                Text("${mins}m ${secs}s", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = palette.textMuted)
                                            }
                                        }
                                        QuizlyBadge(
                                            text = "${att.percentage}%",
                                            tone = if (att.percentage >= 70) BadgeTone.SUCCESS else BadgeTone.DANGER,
                                            isMono = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "settings" -> {
                    SettingsView(
                        profile = profile,
                        themePreference = themePreference,
                        authBusy = authBusy,
                        onChangeTheme = onChangeTheme,
                        onSaveDisplayName = onSaveDisplayName,
                        onSignOut = onSignOut,
                        onNotify = onNotify
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = QuizlyTheme.palette.text
) {
    val palette = QuizlyTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.bgSecondary)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = valueColor
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.textMuted,
            textAlign = TextAlign.Center
        )
    }
}
