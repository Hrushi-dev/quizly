package com.example.ui.teacher

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.QuizAttemptDocument
import com.example.model.QuizDifficulty
import com.example.model.QuizDocument
import com.example.model.QuizDraft
import com.example.model.QuizQuestion
import com.example.model.QuizQuestionTypeFilter
import com.example.model.UserProfile
import com.example.ui.components.BadgeTone
import com.example.ui.components.DashboardSkeleton
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlyEmptyState
import com.example.ui.components.QuizlyTextField
import com.example.ui.components.TeacherWorkflowIllustration
import com.example.ui.layout.AppShell
import com.example.ui.layout.NavTabItem
import com.example.ui.settings.SettingsView
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import com.example.ui.theme.ThemePreference
import com.example.util.formatShortDate

private val TEACHER_TABS = listOf(
    NavTabItem("quizzes", "My Quizzes", Icons.Filled.Home),
    NavTabItem("analytics", "Analytics", Icons.Filled.BarChart),
    NavTabItem("create", "Create Quiz", Icons.Filled.Add, isCenterAction = true),
    NavTabItem("settings", "Settings", Icons.Filled.Settings)
)

private enum class QuizStatusFilter { ALL, PUBLISHED, DRAFT }

@Composable
fun TeacherDashboardScreen(
    profile: UserProfile,
    uiState: TeacherUiState,
    isDark: Boolean,
    themePreference: ThemePreference,
    authBusy: Boolean,
    onChangeTheme: (ThemePreference) -> Unit,
    onToggleTheme: () -> Unit,
    onSaveDisplayName: suspend (String) -> Result<String>,
    onSignOut: () -> Unit,
    onStartNewQuizGenerator: () -> Unit,
    onSetEditingDraft: (QuizDraft?) -> Unit,
    onOpenQuizForEdit: (QuizDocument) -> Unit,
    onGenerateDraft: suspend (Uri?, String, Int, QuizDifficulty, QuizQuestionTypeFilter) -> Result<QuizDraft>,
    onRegenerateQuestion: suspend (QuizDraft, QuizQuestion) -> Result<QuizQuestion>,
    onSaveQuiz: (QuizDraft, Boolean, (Result<QuizDocument>) -> Unit) -> Unit,
    onDeleteQuiz: (QuizDocument, (Result<Unit>) -> Unit) -> Unit,
    onSelectAnalyticsQuiz: (String) -> Unit,
    attemptsForQuiz: (String) -> List<QuizAttemptDocument>,
    onNotify: (String) -> Unit
) {
    val palette = QuizlyTheme.palette
    val context = LocalContext.current

    var activeTab by rememberSaveable { mutableStateOf("quizzes") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf(QuizStatusFilter.ALL) }

    var shareQuiz by remember { mutableStateOf<QuizDocument?>(null) }
    var previewQuiz by remember { mutableStateOf<QuizDocument?>(null) }
    var quizToDelete by remember { mutableStateOf<QuizDocument?>(null) }
    var analyticsQuizMenuOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != "quizzes") {
        if (activeTab == "create" && uiState.editingDraft != null) {
            onSetEditingDraft(null)
            if (uiState.editingDraft.id != null) activeTab = "quizzes"
        } else {
            onSetEditingDraft(null)
            activeTab = "quizzes"
        }
    }

    val attemptsByQuiz = remember(uiState.allAttempts) {
        uiState.allAttempts.groupBy { it.quizId }.mapValues { (_, list) ->
            val avg = (list.sumOf { it.percentage }.toDouble() / list.size.toDouble()).toInt()
            list.size to avg
        }
    }

    val publishedCount = remember(uiState.quizzes) { uiState.quizzes.count { it.isPublished } }
    val uniqueStudents = remember(uiState.allAttempts) { uiState.allAttempts.map { it.studentId }.toSet().size }
    val overallAvg = remember(uiState.allAttempts) {
        if (uiState.allAttempts.isEmpty()) null
        else (uiState.allAttempts.sumOf { it.percentage }.toDouble() / uiState.allAttempts.size).toInt()
    }

    val liveSessions = remember(uiState.quizzes) {
        uiState.quizzes.filter { it.isPublished }.take(4)
    }

    val recentActivity = remember(uiState.allAttempts) {
        uiState.allAttempts.take(5)
    }

    val filteredQuizzes = remember(uiState.quizzes, statusFilter, searchQuery) {
        val qLower = searchQuery.trim().lowercase()
        uiState.quizzes.filter { quiz ->
            when (statusFilter) {
                QuizStatusFilter.PUBLISHED -> if (!quiz.isPublished) return@filter false
                QuizStatusFilter.DRAFT -> if (quiz.isPublished) return@filter false
                QuizStatusFilter.ALL -> Unit
            }
            if (qLower.isEmpty()) true
            else quiz.title.lowercase().contains(qLower) || quiz.joinCode.lowercase().contains(qLower)
        }
    }

    val firstName = profile.displayName.trim().split(Regex("\\s+")).firstOrNull()
        ?.ifBlank { "Educator" } ?: "Educator"

    val selectedAnalyticsQuiz = uiState.quizzes.firstOrNull { it.id == uiState.analyticsQuizId }
        ?: uiState.quizzes.firstOrNull()

    AppShell(
        profile = profile,
        tabs = TEACHER_TABS,
        activeTab = activeTab,
        onSelectTab = { tab ->
            if (tab != "create") onSetEditingDraft(null)
            activeTab = tab
        },
        isDark = isDark,
        onToggleTheme = onToggleTheme,
        headerRight = if (activeTab != "create") {
            {
                QuizlyButton(
                    onClick = {
                        onStartNewQuizGenerator()
                        activeTab = "create"
                    },
                    variant = QuizlyButtonVariant.PRIMARY,
                    minHeight = 38.dp,
                    horizontalPadding = 12.dp,
                    tag = "teacher_header_create_btn"
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create Quiz", modifier = Modifier.size(16.dp))
                    Text("Create", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            when (activeTab) {
                "quizzes" -> {
                    // Teacher Hero Banner (Deep Navy #021C4F -> Crimson #C50337)
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF021C4F), Color(0xFF0A2E75), Color(0xFFC50337))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                            .padding(22.dp)
                    ) {
                        val showIllustration = maxWidth >= 520.dp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Educator Studio · $firstName",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "Teach with clarity.",
                                    fontFamily = CormorantGaramondFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 30.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Build assessments from lecture decks, manage live join codes, and review class performance.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        onClick = {
                                            onStartNewQuizGenerator()
                                            activeTab = "create"
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White,
                                        modifier = Modifier.defaultMinSize(minHeight = 42.dp).testTag("teacher_banner_create_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFFC50337), modifier = Modifier.size(16.dp))
                                            Text("Create Quiz", color = Color(0xFF021C4F), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        }
                                    }
                                    if (uiState.quizzes.isNotEmpty()) {
                                        Surface(
                                            onClick = { activeTab = "analytics" },
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                            modifier = Modifier.defaultMinSize(minHeight = 42.dp).testTag("teacher_banner_analytics_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Filled.BarChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Text("Analytics", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            if (showIllustration) {
                                Spacer(modifier = Modifier.width(16.dp))
                                TeacherWorkflowIllustration(
                                    modifier = Modifier.width(190.dp).height(132.dp)
                                )
                            }
                        }
                    }

                    when {
                        uiState.loadingQuizzes -> DashboardSkeleton()
                        uiState.quizzes.isEmpty() -> {
                            QuizlyEmptyState(
                                icon = Icons.Filled.Description,
                                title = "Create your first AI quiz",
                                description = "Upload a lecture PDF or PowerPoint deck to generate editable questions and a 6-character join code.",
                                actionLabel = "Create Quiz",
                                onAction = {
                                    onStartNewQuizGenerator()
                                    activeTab = "create"
                                }
                            )
                        }
                        else -> {
                            // Structured KPI Metrics (2x2 on phone)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TeacherKpiCard(
                                        label = "My Quizzes",
                                        value = uiState.quizzes.size.toString(),
                                        valueColor = palette.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TeacherKpiCard(
                                        label = "Live Sessions",
                                        value = publishedCount.toString(),
                                        valueColor = palette.accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TeacherKpiCard(
                                        label = "Submissions",
                                        value = uiState.allAttempts.size.toString(),
                                        valueColor = palette.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TeacherKpiCard(
                                        label = "Class Average",
                                        value = overallAvg?.let { "$it%" } ?: "—",
                                        valueColor = palette.success,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Filter Pills & Search Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val filterItems = listOf(
                                        QuizStatusFilter.ALL to "All (${uiState.quizzes.size})",
                                        QuizStatusFilter.PUBLISHED to "Published",
                                        QuizStatusFilter.DRAFT to "Drafts"
                                    )
                                    filterItems.forEach { (filter, label) ->
                                        val selected = statusFilter == filter
                                        QuizlyButton(
                                            onClick = { statusFilter = filter },
                                            variant = if (selected) QuizlyButtonVariant.PRIMARY else QuizlyButtonVariant.SECONDARY,
                                            minHeight = 36.dp,
                                            horizontalPadding = 14.dp,
                                            tag = "teacher_filter_${filter.name.lowercase()}"
                                        ) {
                                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                QuizlyButton(
                                    onClick = { searchOpen = !searchOpen },
                                    variant = QuizlyButtonVariant.SECONDARY,
                                    minHeight = 36.dp,
                                    horizontalPadding = 12.dp,
                                    tag = "teacher_search_toggle"
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("Search", fontSize = 12.sp)
                                }
                            }

                            if (searchOpen) {
                                QuizlyTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = "Search quiz title or join code...",
                                    cornerRadius = 999.dp,
                                    leadingIcon = {
                                        Icon(Icons.Filled.Search, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                    },
                                    trailingIcon = if (searchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    } else null
                                )
                            }

                            if (filteredQuizzes.isEmpty()) {
                                QuizlyEmptyState(
                                    icon = Icons.Filled.Search,
                                    title = "No matching quizzes",
                                    description = "Reset your search or status filter.",
                                    actionLabel = "Reset",
                                    onAction = {
                                        searchQuery = ""
                                        statusFilter = QuizStatusFilter.ALL
                                    }
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    filteredQuizzes.forEach { quiz ->
                                        TeacherQuizItemCard(
                                            quiz = quiz,
                                            participation = attemptsByQuiz[quiz.id],
                                            onCopyCode = {
                                                if (copyTextToClipboard(context, "QUIZLY Code", quiz.joinCode)) {
                                                    onNotify("Copied ${quiz.joinCode}")
                                                }
                                            },
                                            onEdit = {
                                                onOpenQuizForEdit(quiz)
                                                activeTab = "create"
                                            },
                                            onPreview = { previewQuiz = quiz },
                                            onAnalytics = {
                                                onSelectAnalyticsQuiz(quiz.id)
                                                activeTab = "analytics"
                                            },
                                            onShare = { shareQuiz = quiz },
                                            onDelete = { quizToDelete = quiz }
                                        )
                                    }
                                }
                            }

                            // Live Quiz Sessions Card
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
                                        Icon(Icons.Filled.Podcasts, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                        Text("Quiz Sessions", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                    }
                                    QuizlyBadge(
                                        text = "$publishedCount live",
                                        tone = BadgeTone.ACCENT,
                                        isMono = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (liveSessions.isEmpty()) {
                                    Text(
                                        text = "Publish a quiz to generate an active 6-character join code.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        liveSessions.forEach { q ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(palette.bgSecondary)
                                                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = q.title,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.text,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = q.joinCode,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 12.sp,
                                                        color = palette.accent
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { shareQuiz = q },
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(palette.surface)
                                                        .border(1.dp, palette.borderStrong, RoundedCornerShape(10.dp))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Share,
                                                        contentDescription = "Share ${q.title}",
                                                        tint = palette.text,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Recent Submissions Card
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
                                        Icon(Icons.Filled.Timeline, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                        Text("Recent Submissions", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Group, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = uniqueStudents.toString(),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            color = palette.textMuted
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (recentActivity.isEmpty()) {
                                    Text(
                                        text = "Student submissions will appear here once attempts are completed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                } else {
                                    recentActivity.forEachIndexed { idx, att ->
                                        if (idx > 0) {
                                            HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onSelectAnalyticsQuiz(att.quizId)
                                                    activeTab = "analytics"
                                                }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = att.studentName,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = att.quizTitle,
                                                    fontSize = 11.sp,
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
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
                }

                "create" -> {
                    val editingDraft = uiState.editingDraft
                    if (editingDraft != null) {
                        QuizEditorScreen(
                            initialDraft = editingDraft,
                            saving = uiState.savingQuiz,
                            onCancel = {
                                onSetEditingDraft(null)
                                if (editingDraft.id != null) activeTab = "quizzes"
                            },
                            onSave = { draftToSave, publish ->
                                onSaveQuiz(draftToSave, publish) { result ->
                                    result.fold(
                                        onSuccess = { saved ->
                                            activeTab = "quizzes"
                                            if (publish) {
                                                shareQuiz = saved
                                                onNotify("Published · Code ${saved.joinCode}")
                                            } else {
                                                onNotify("Draft saved.")
                                            }
                                        },
                                        onFailure = { err ->
                                            onNotify(err.localizedMessage ?: "Failed to save quiz.")
                                        }
                                    )
                                }
                            },
                            onRegenerateQuestion = onRegenerateQuestion,
                            onNotify = onNotify
                        )
                    } else {
                        QuizGeneratorScreen(
                            onGenerateDraft = onGenerateDraft,
                            onGenerated = { generatedDraft ->
                                onSetEditingDraft(generatedDraft)
                            }
                        )
                    }
                }

                "analytics" -> {
                    if (uiState.quizzes.isEmpty()) {
                        QuizlyEmptyState(
                            icon = Icons.Filled.BarChart,
                            title = "No analytics yet",
                            description = "Create and publish a quiz first to review class analytics.",
                            actionLabel = "Create Quiz",
                            onAction = {
                                onStartNewQuizGenerator()
                                activeTab = "create"
                            }
                        )
                    } else {
                        if (uiState.quizzes.size > 1 && selectedAnalyticsQuiz != null) {
                            Box {
                                Surface(
                                    onClick = { analyticsQuizMenuOpen = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.bgSecondary,
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${selectedAnalyticsQuiz.title} (${selectedAnalyticsQuiz.joinCode})",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = palette.textSecondary)
                                    }
                                }
                                DropdownMenu(
                                    expanded = analyticsQuizMenuOpen,
                                    onDismissRequest = { analyticsQuizMenuOpen = false }
                                ) {
                                    uiState.quizzes.forEach { q ->
                                        DropdownMenuItem(
                                            text = { Text("${q.title} (${q.joinCode})") },
                                            onClick = {
                                                onSelectAnalyticsQuiz(q.id)
                                                analyticsQuizMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedAnalyticsQuiz != null) {
                            QuizAnalyticsScreen(
                                quiz = selectedAnalyticsQuiz,
                                attempts = attemptsForQuiz(selectedAnalyticsQuiz.id),
                                loading = uiState.loadingAttempts,
                                onNotify = onNotify
                            )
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

    shareQuiz?.let { quiz ->
        QuizShareSheet(
            quiz = quiz,
            onDismiss = { shareQuiz = null },
            onNotify = onNotify
        )
    }

    previewQuiz?.let { quiz ->
        QuizPreviewDialog(
            title = quiz.title,
            timeLimitMinutes = quiz.timeLimitMinutes,
            questions = quiz.questions,
            onDismiss = { previewQuiz = null }
        )
    }

    quizToDelete?.let { quiz ->
        Dialog(onDismissRequest = { if (!uiState.deletingQuiz) quizToDelete = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp),
                shape = RoundedCornerShape(24.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.borderStrong),
                shadowElevation = 16.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Delete Quiz?", style = MaterialTheme.typography.titleLarge, color = palette.text)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Remove \"${quiz.title}\" (${quiz.joinCode})?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuizlyButton(
                            onClick = { quizToDelete = null },
                            variant = QuizlyButtonVariant.SECONDARY,
                            enabled = !uiState.deletingQuiz,
                            modifier = Modifier.weight(1f),
                            tag = "delete_quiz_cancel_btn"
                        ) {
                            Text("Cancel")
                        }
                        QuizlyButton(
                            onClick = {
                                onDeleteQuiz(quiz) { result ->
                                    quizToDelete = null
                                    onNotify(
                                        if (result.isSuccess) "Quiz deleted."
                                        else result.exceptionOrNull()?.localizedMessage ?: "Failed to delete quiz."
                                    )
                                }
                            },
                            variant = QuizlyButtonVariant.DANGER,
                            loading = uiState.deletingQuiz,
                            modifier = Modifier.weight(1f),
                            tag = "delete_quiz_confirm_btn"
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherKpiCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = QuizlyTheme.palette
    QuizlyCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(text = label, fontSize = 12.sp, color = palette.textMuted)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherQuizItemCard(
    quiz: QuizDocument,
    participation: Pair<Int, Int>?,
    onCopyCode: () -> Unit,
    onEdit: () -> Unit,
    onPreview: () -> Unit,
    onAnalytics: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = QuizlyTheme.palette
    val ms = quiz.updatedAt?.toDate()?.time ?: 0L
    val dateLabel = if (ms > 0L) formatShortDate(ms) else "Today"
    val timerText = if (quiz.timeLimitMinutes > 0) "${quiz.timeLimitMinutes}m" else "Untimed"
    val metaLine = buildString {
        append("${quiz.questions.size} Qs · $timerText")
        if (participation != null) {
            append(" · ${participation.first} entries (${participation.second}%)")
        }
    }

    QuizlyCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgSecondary)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuizlyBadge(
                            text = if (quiz.isPublished) "Live" else "Draft",
                            tone = if (quiz.isPublished) BadgeTone.SUCCESS else BadgeTone.NEUTRAL
                        )
                        Text(text = dateLabel, fontSize = 11.sp, color = palette.textMuted)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = quiz.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = metaLine,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = palette.textMuted
                    )
                }
            }

            QuizlyButton(
                onClick = onCopyCode,
                variant = QuizlyButtonVariant.SECONDARY,
                minHeight = 36.dp,
                horizontalPadding = 10.dp
            ) {
                Text(
                    text = quiz.joinCode,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy code", tint = palette.textMuted, modifier = Modifier.size(13.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = palette.border)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuizlyButton(
                    onClick = onEdit,
                    variant = QuizlyButtonVariant.SECONDARY,
                    minHeight = 36.dp,
                    horizontalPadding = 10.dp
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Edit", fontSize = 12.sp)
                }
                QuizlyButton(
                    onClick = onPreview,
                    variant = QuizlyButtonVariant.SECONDARY,
                    minHeight = 36.dp,
                    horizontalPadding = 10.dp
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Preview", fontSize = 12.sp)
                }
                QuizlyButton(
                    onClick = onAnalytics,
                    variant = QuizlyButtonVariant.SECONDARY,
                    minHeight = 36.dp,
                    horizontalPadding = 10.dp
                ) {
                    Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Analytics", fontSize = 12.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (quiz.isPublished) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accentBorder, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share join code", tint = palette.accent, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.dangerSoft)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete quiz", tint = palette.danger, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
