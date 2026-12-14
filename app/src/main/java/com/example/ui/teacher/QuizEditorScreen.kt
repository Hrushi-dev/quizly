package com.example.ui.teacher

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuestionKind
import com.example.model.QuizDraft
import com.example.model.QuizQuestion
import com.example.ui.components.BadgeTone
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlyTextField
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import kotlinx.coroutines.launch

private val TIMER_OPTIONS = listOf(
    0 to "No time limit",
    5 to "5 minutes",
    10 to "10 minutes",
    15 to "15 minutes",
    20 to "20 minutes",
    30 to "30 minutes",
    45 to "45 minutes",
    60 to "60 minutes"
)

private val ATTEMPT_LIMIT_OPTIONS = listOf(
    1 to "1 attempt",
    2 to "2 attempts",
    3 to "3 attempts",
    5 to "5 attempts",
    0 to "Unlimited attempts"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizEditorScreen(
    initialDraft: QuizDraft,
    saving: Boolean,
    onCancel: () -> Unit,
    onSave: (QuizDraft, Boolean) -> Unit,
    onRegenerateQuestion: suspend (QuizDraft, QuizQuestion) -> Result<QuizQuestion>,
    onNotify: (String) -> Unit
) {
    val palette = QuizlyTheme.palette
    val scope = rememberCoroutineScope()

    var draft by remember(initialDraft.id, initialDraft.title) { mutableStateOf(initialDraft) }
    var regeneratingId by remember { mutableStateOf<String?>(null) }
    var previewOpen by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var timerMenuOpen by remember { mutableStateOf(false) }
    var attemptMenuOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = !saving, onBack = onCancel)

    fun updateQuestion(questionId: String, transform: (QuizQuestion) -> QuizQuestion) {
        draft = draft.copy(
            questions = draft.questions.map { q -> if (q.id == questionId) transform(q) else q }
        )
    }

    fun changeQuestionType(questionId: String, nextKind: QuestionKind) {
        updateQuestion(questionId) { q ->
            if (q.kind == nextKind) return@updateQuestion q
            when (nextKind) {
                QuestionKind.TRUE_FALSE -> q.copy(
                    type = QuestionKind.TRUE_FALSE.wireValue,
                    options = listOf("True", "False"),
                    correctAnswer = "True"
                )
                QuestionKind.SHORT_ANSWER -> q.copy(
                    type = QuestionKind.SHORT_ANSWER.wireValue,
                    options = emptyList(),
                    correctAnswer = q.correctAnswer
                )
                QuestionKind.MCQ -> {
                    val nextOptions = if (q.options.size >= 2) {
                        q.options
                    } else {
                        listOf("Option A", "Option B", "Option C", "Option D")
                    }
                    q.copy(
                        type = QuestionKind.MCQ.wireValue,
                        options = nextOptions,
                        correctAnswer = if (q.correctAnswer in nextOptions) q.correctAnswer else nextOptions.first()
                    )
                }
            }
        }
    }

    fun moveQuestion(index: Int, delta: Int) {
        val target = index + delta
        if (target !in draft.questions.indices) return
        val mutable = draft.questions.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        draft = draft.copy(questions = mutable)
    }

    fun deleteQuestion(id: String) {
        if (draft.questions.size <= 1) {
            errorMessage = "A quiz must have at least one question."
            return
        }
        draft = draft.copy(questions = draft.questions.filter { it.id != id })
    }

    fun addManualQuestion() {
        if (draft.questions.size >= 30) {
            onNotify("Maximum of 30 questions per quiz reached.")
            return
        }
        val newQ = QuizQuestion(
            id = "q_${System.currentTimeMillis()}_${draft.questions.size + 1}",
            type = QuestionKind.MCQ.wireValue,
            prompt = "",
            options = listOf("Option A", "Option B", "Option C", "Option D"),
            correctAnswer = "Option A",
            explanation = ""
        )
        draft = draft.copy(questions = draft.questions + newQ)
    }

    fun validateAndSubmit(publish: Boolean) {
        errorMessage = null
        if (draft.title.trim().isEmpty()) {
            errorMessage = "Please enter a quiz title."
            return
        }
        if (draft.questions.isEmpty()) {
            errorMessage = "Add at least one question before saving."
            return
        }
        draft.questions.forEachIndexed { idx, q ->
            val qNum = idx + 1
            if (q.prompt.trim().isEmpty()) {
                errorMessage = "Question $qNum is missing its prompt text."
                return
            }
            if (q.kind == QuestionKind.MCQ) {
                val filled = q.options.map { it.trim() }.filter { it.isNotEmpty() }
                if (filled.size < 2) {
                    errorMessage = "Question $qNum needs at least 2 answer options."
                    return
                }
                if (q.correctAnswer.trim() !in filled) {
                    errorMessage = "Question $qNum needs a selected correct answer matching an option."
                    return
                }
            } else if (q.correctAnswer.trim().isEmpty()) {
                errorMessage = "Question $qNum is missing its correct answer."
                return
            }
        }
        onSave(draft.copy(isPublished = publish), publish)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Top Action Bar
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuizlyButton(
                onClick = onCancel,
                variant = QuizlyButtonVariant.SECONDARY,
                minHeight = 40.dp,
                horizontalPadding = 14.dp,
                tag = "editor_back_btn"
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Back", fontSize = 13.sp)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuizlyButton(
                    onClick = { previewOpen = true },
                    variant = QuizlyButtonVariant.SECONDARY,
                    enabled = draft.questions.isNotEmpty(),
                    minHeight = 40.dp,
                    horizontalPadding = 12.dp,
                    tag = "editor_preview_btn"
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text("Preview", fontSize = 12.sp)
                }

                QuizlyButton(
                    onClick = { validateAndSubmit(false) },
                    variant = QuizlyButtonVariant.SECONDARY,
                    enabled = !saving,
                    minHeight = 40.dp,
                    horizontalPadding = 12.dp,
                    tag = "editor_save_draft_btn"
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text("Save Draft", fontSize = 12.sp)
                }

                QuizlyButton(
                    onClick = { validateAndSubmit(true) },
                    variant = QuizlyButtonVariant.PRIMARY,
                    loading = saving,
                    minHeight = 40.dp,
                    horizontalPadding = 14.dp,
                    tag = "editor_publish_btn"
                ) {
                    if (!saving) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = if (draft.isPublished) "Save & Update" else "Publish & Share",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        HorizontalDivider(color = palette.border)

        if (!errorMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.dangerSoft)
                    .border(1.dp, palette.danger.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = palette.danger)
            }
        }

        // Assessment Settings Card
        QuizlyCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Assessment Settings", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Text(
                        text = "${draft.questions.size} questions · ${draft.difficulty.label.lowercase()} difficulty",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuizlyBadge(
                        text = if (draft.isPublished) "Published" else "Draft",
                        tone = if (draft.isPublished) BadgeTone.SUCCESS else BadgeTone.NEUTRAL
                    )
                    if (!draft.joinCode.isNullOrBlank()) {
                        QuizlyBadge(
                            text = "Code ${draft.joinCode}",
                            tone = BadgeTone.ACCENT,
                            isMono = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Quiz Title", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            QuizlyTextField(
                value = draft.title,
                onValueChange = { if (it.length <= 180) draft = draft.copy(title = it) },
                placeholder = "Enter quiz title...",
                modifier = Modifier.testTag("editor_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Short Description", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            QuizlyTextField(
                value = draft.description,
                onValueChange = { if (it.length <= 600) draft = draft.copy(description = it) },
                placeholder = "Brief overview for students...",
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.testTag("editor_desc_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = palette.border)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Countdown Timer Dropdown
                Box(modifier = Modifier.weight(1f)) {
                    Column {
                        Text("Countdown Timer", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = { timerMenuOpen = true },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.bgSecondary,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = TIMER_OPTIONS.firstOrNull { it.first == draft.timeLimitMinutes }?.second
                                        ?: "${draft.timeLimitMinutes} minutes",
                                    fontSize = 13.sp,
                                    color = palette.text
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = palette.textSecondary)
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = timerMenuOpen,
                        onDismissRequest = { timerMenuOpen = false }
                    ) {
                        TIMER_OPTIONS.forEach { (mins, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    draft = draft.copy(timeLimitMinutes = mins)
                                    timerMenuOpen = false
                                }
                            )
                        }
                    }
                }

                // Attempt Limit Dropdown
                Box(modifier = Modifier.weight(1f)) {
                    Column {
                        Text("Attempt Limit", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = { attemptMenuOpen = true },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.bgSecondary,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ATTEMPT_LIMIT_OPTIONS.firstOrNull { it.first == draft.attemptLimit }?.second
                                        ?: "${draft.attemptLimit} attempts",
                                    fontSize = 13.sp,
                                    color = palette.text
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = palette.textSecondary)
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = attemptMenuOpen,
                        onDismissRequest = { attemptMenuOpen = false }
                    ) {
                        ATTEMPT_LIMIT_OPTIONS.forEach { (limit, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    draft = draft.copy(attemptLimit = limit)
                                    attemptMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Randomize Order", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (draft.randomizeOrder) "On" else "Off",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (draft.randomizeOrder) palette.accent else palette.textMuted
                    )
                    Switch(
                        checked = draft.randomizeOrder,
                        onCheckedChange = { draft = draft.copy(randomizeOrder = it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.accent,
                            uncheckedTrackColor = palette.track
                        )
                    )
                }
            }
        }

        // Question Editor Header
        Text(
            text = "Questions (${draft.questions.size} / 30)",
            style = MaterialTheme.typography.titleMedium,
            color = palette.text
        )

        // Question Cards
        draft.questions.forEachIndexed { index, q ->
            val isRegenerating = regeneratingId == q.id
            var kindMenuOpen by remember(q.id) { mutableStateOf(false) }

            QuizlyCard(cornerRadius = 20.dp) {
                // Question Header Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accentSoft)
                                .border(1.dp, palette.accentBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Q${index + 1}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }

                        Box {
                            Surface(
                                onClick = { kindMenuOpen = true },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.bgSecondary,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(q.kind.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.text)
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textSecondary)
                                }
                            }
                            DropdownMenu(
                                expanded = kindMenuOpen,
                                onDismissRequest = { kindMenuOpen = false }
                            ) {
                                QuestionKind.entries.forEach { kind ->
                                    DropdownMenuItem(
                                        text = { Text(kind.label) },
                                        onClick = {
                                            changeQuestionType(q.id, kind)
                                            kindMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuizlyButton(
                            onClick = {
                                errorMessage = null
                                regeneratingId = q.id
                                scope.launch {
                                    val res = onRegenerateQuestion(draft, q)
                                    regeneratingId = null
                                    res.fold(
                                        onSuccess = { replacement ->
                                            updateQuestion(q.id) { replacement.copy(id = q.id) }
                                            onNotify("Question regenerated with AI.")
                                        },
                                        onFailure = { err ->
                                            errorMessage = err.localizedMessage ?: "Could not regenerate question."
                                        }
                                    )
                                }
                            },
                            variant = QuizlyButtonVariant.OUTLINE,
                            loading = isRegenerating,
                            minHeight = 36.dp,
                            horizontalPadding = 10.dp
                        ) {
                            if (!isRegenerating) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                            Text("Regenerate", fontSize = 11.sp)
                        }

                        IconButton(
                            onClick = { moveQuestion(index, -1) },
                            enabled = index > 0,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move question up", modifier = Modifier.size(16.dp), tint = palette.textSecondary)
                        }
                        IconButton(
                            onClick = { moveQuestion(index, 1) },
                            enabled = index < draft.questions.lastIndex,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move question down", modifier = Modifier.size(16.dp), tint = palette.textSecondary)
                        }
                        IconButton(
                            onClick = { deleteQuestion(q.id) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete question", modifier = Modifier.size(16.dp), tint = palette.danger)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = palette.border)
                Spacer(modifier = Modifier.height(12.dp))

                Text("Question Prompt", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                QuizlyTextField(
                    value = q.prompt,
                    onValueChange = { text ->
                        if (text.length <= 500) updateQuestion(q.id) { it.copy(prompt = text) }
                    },
                    placeholder = "Enter the question...",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(12.dp))

                when (q.kind) {
                    QuestionKind.MCQ -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Options (select the correct answer)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary
                            )
                            if (q.options.size < 6) {
                                QuizlyButton(
                                    onClick = {
                                        updateQuestion(q.id) { prev ->
                                            if (prev.options.size >= 6) prev
                                            else prev.copy(options = prev.options + "Option ${prev.options.size + 1}")
                                        }
                                    },
                                    variant = QuizlyButtonVariant.GHOST,
                                    minHeight = 34.dp,
                                    horizontalPadding = 8.dp
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                                    Text("Add Option", color = palette.accent, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            q.options.forEachIndexed { optIdx, opt ->
                                val isCorrect = q.correctAnswer == opt && opt.trim().isNotEmpty()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCorrect) palette.success else palette.bgSecondary)
                                            .border(
                                                1.dp,
                                                if (isCorrect) palette.success else palette.borderStrong,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                updateQuestion(q.id) { prev -> prev.copy(correctAnswer = opt) }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Mark option ${optIdx + 1} as correct",
                                            tint = if (isCorrect) Color.White else palette.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    QuizlyTextField(
                                        value = opt,
                                        onValueChange = { nextVal ->
                                            if (nextVal.length <= 220) {
                                                updateQuestion(q.id) { prev ->
                                                    val oldVal = prev.options.getOrNull(optIdx) ?: ""
                                                    val updatedOptions = prev.options.mapIndexed { i, o ->
                                                        if (i == optIdx) nextVal else o
                                                    }
                                                    val updatedCorrect = if (prev.correctAnswer == oldVal) nextVal else prev.correctAnswer
                                                    prev.copy(options = updatedOptions, correctAnswer = updatedCorrect)
                                                }
                                            }
                                        },
                                        placeholder = "Option ${optIdx + 1}",
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (q.options.size > 2) {
                                        IconButton(
                                            onClick = {
                                                updateQuestion(q.id) { prev ->
                                                    if (prev.options.size <= 2) return@updateQuestion prev
                                                    val removed = prev.options[optIdx]
                                                    val remaining = prev.options.filterIndexed { i, _ -> i != optIdx }
                                                    val nextCorrect = if (prev.correctAnswer == removed) remaining.first() else prev.correctAnswer
                                                    prev.copy(options = remaining, correctAnswer = nextCorrect)
                                                }
                                            },
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Remove option",
                                                tint = palette.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    QuestionKind.TRUE_FALSE -> {
                        Text("Correct Answer", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf("True", "False").forEach { choice ->
                                val active = q.correctAnswer == choice
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) palette.successSoft else palette.bgSecondary)
                                        .border(
                                            1.dp,
                                            if (active) palette.success else palette.borderStrong,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            updateQuestion(q.id) { it.copy(correctAnswer = choice) }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                ) {
                                    if (active) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = palette.success, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = choice,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (active) palette.success else palette.text
                                    )
                                }
                            }
                        }
                    }

                    QuestionKind.SHORT_ANSWER -> {
                        Text(
                            text = "Model Answer (used by AI for semantic grading)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        QuizlyTextField(
                            value = q.correctAnswer,
                            onValueChange = { text ->
                                if (text.length <= 300) updateQuestion(q.id) { it.copy(correctAnswer = text) }
                            },
                            placeholder = "Concise reference answer..."
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "AI Explanation (shown after submission)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                QuizlyTextField(
                    value = q.explanation,
                    onValueChange = { text ->
                        if (text.length <= 600) updateQuestion(q.id) { it.copy(explanation = text) }
                    },
                    placeholder = "Brief explanation of why this answer is correct...",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4
                )
            }
        }

        if (draft.questions.size < 30) {
            QuizlyButton(
                onClick = ::addManualQuestion,
                variant = QuizlyButtonVariant.OUTLINE,
                modifier = Modifier.fillMaxWidth(),
                tag = "editor_add_manual_btn"
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Add Question Manually", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (previewOpen) {
        QuizPreviewDialog(
            title = draft.title,
            timeLimitMinutes = draft.timeLimitMinutes,
            questions = draft.questions,
            onDismiss = { previewOpen = false }
        )
    }
}
