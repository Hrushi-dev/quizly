package com.example.ui.guest

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuestionKind
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCanvas
import com.example.ui.components.QuizlyCard
import com.example.ui.components.ScoreRing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import com.example.util.formatClock
import kotlinx.coroutines.delay

private data class DemoQuestion(
    val id: String,
    val type: QuestionKind,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String
)

private val DEMO_QUESTIONS = listOf(
    DemoQuestion(
        id = "demo_1",
        type = QuestionKind.MCQ,
        prompt = "Which organelle generates most of a eukaryotic cell’s ATP via oxidative phosphorylation?",
        options = listOf("Mitochondrion", "Golgi apparatus", "Smooth endoplasmic reticulum", "Lysosome"),
        correctAnswer = "Mitochondrion",
        explanation = "The inner mitochondrial membrane houses the electron transport chain and ATP synthase for oxidative phosphorylation."
    ),
    DemoQuestion(
        id = "demo_2",
        type = QuestionKind.TRUE_FALSE,
        prompt = "True or False: Glycolysis requires oxygen to convert glucose into pyruvate.",
        options = listOf("True", "False"),
        correctAnswer = "False",
        explanation = "Glycolysis is an anaerobic pathway occurring in the cytoplasm and proceeds without oxygen."
    ),
    DemoQuestion(
        id = "demo_3",
        type = QuestionKind.MCQ,
        prompt = "In the Bohr effect, how does elevated CO₂ in active muscle affect hemoglobin?",
        options = listOf(
            "Lowers blood pH, promoting oxygen release to active tissues",
            "Increases hemoglobin affinity to lock oxygen inside red blood cells",
            "Converts hemoglobin directly into myoglobin",
            "Halts ATP synthesis until arterial pressure rises"
        ),
        correctAnswer = "Lowers blood pH, promoting oxygen release to active tissues",
        explanation = "Higher CO₂ lowers blood pH, shifting the oxygen dissociation curve right where metabolic demand is highest."
    ),
    DemoQuestion(
        id = "demo_4",
        type = QuestionKind.MCQ,
        prompt = "What acts as the final electron acceptor at the end of the mitochondrial electron transport chain?",
        options = listOf("Oxygen", "Pyruvate", "NAD⁺", "Carbon dioxide"),
        correctAnswer = "Oxygen",
        explanation = "Oxygen accepts low-energy electrons and combines with protons to form water, keeping the electron transport chain flowing."
    )
)

@Composable
fun GuestDemoScreen(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onExit: () -> Unit,
    onRegisterRole: (UserRole) -> Unit
) {
    BackHandler { onExit() }

    QuizlyTheme(role = UserRole.STUDENT, isDark = isDark) {
        val palette = QuizlyTheme.palette
        var index by remember { mutableIntStateOf(0) }
        val answers = remember { mutableStateMapOf<String, String>() }
        var completed by remember { mutableStateOf(false) }
        var secondsLeft by remember { mutableIntStateOf(240) }
        var elapsedSeconds by remember { mutableIntStateOf(0) }

        LaunchedEffect(completed) {
            while (!completed) {
                delay(1000L)
                elapsedSeconds += 1
                if (secondsLeft <= 1) {
                    secondsLeft = 0
                    completed = true
                } else {
                    secondsLeft -= 1
                }
            }
        }

        val current = DEMO_QUESTIONS[index]
        val answeredCount = DEMO_QUESTIONS.count { !answers[it.id].isNullOrBlank() }
        val correctCount = DEMO_QUESTIONS.count { answers[it.id] == it.correctAnswer }
        val percentage = ((correctCount.toDouble() / DEMO_QUESTIONS.size) * 100).toInt()

        QuizlyCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Header
                Surface(
                    color = palette.navBg,
                    tonalElevation = 0.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = onExit,
                                modifier = Modifier
                                    .defaultMinSize(48.dp, 48.dp)
                                    .testTag("guest_demo_exit")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Exit guest demo",
                                    tint = palette.text
                                )
                            }

                            QuizlyBadge(text = "Guest Demo", tone = BadgeTone.ACCENT)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!completed) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.bgSecondary)
                                            .border(1.dp, palette.border, RoundedCornerShape(999.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = "Time remaining",
                                            tint = palette.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = formatClock(secondsLeft),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = palette.text
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onToggleTheme,
                                    modifier = Modifier
                                        .defaultMinSize(48.dp, 48.dp)
                                        .testTag("guest_demo_theme")
                                ) {
                                    Icon(
                                        imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = "Toggle color theme",
                                        tint = palette.text
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = palette.border)
                        if (!completed) {
                            LinearProgressIndicator(
                                progress = { (index + 1).toFloat() / DEMO_QUESTIONS.size },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                                color = palette.accent,
                                trackColor = palette.track
                            )
                        }
                    }
                }

                // Body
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
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (!completed) {
                            QuizlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(20.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QuizlyBadge(
                                        text = if (current.type == QuestionKind.MCQ) "Multiple Choice" else "True / False",
                                        tone = BadgeTone.NEUTRAL
                                    )
                                    Text(
                                        text = "Question ${index + 1} of ${DEMO_QUESTIONS.size}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = current.prompt,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.text
                                )
                                Spacer(modifier = Modifier.height(18.dp))

                                if (current.type == QuestionKind.TRUE_FALSE) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        current.options.forEach { opt ->
                                            val selected = answers[current.id] == opt
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 68.dp)
                                                    .testTag("demo_tf_$opt"),
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (selected) palette.accentSoft else palette.bgSecondary,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) palette.accent else palette.border
                                                ),
                                                onClick = { answers[current.id] = opt }
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(16.dp)
                                                ) {
                                                    Text(
                                                        text = opt,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.text
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        current.options.forEachIndexed { idx, opt ->
                                            val selected = answers[current.id] == opt
                                            val letter = ('A' + idx).toString()
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 54.dp)
                                                    .testTag("demo_opt_$idx"),
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (selected) palette.accentSoft else palette.bgSecondary,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) palette.accent else palette.border
                                                ),
                                                onClick = { answers[current.id] = opt }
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
                                                            Icon(
                                                                imageVector = Icons.Filled.Check,
                                                                contentDescription = null,
                                                                tint = palette.accentInk,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        } else {
                                                            Text(
                                                                text = letter,
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                color = palette.textSecondary
                                                            )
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
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QuizlyButton(
                                    onClick = { index = (index - 1).coerceAtLeast(0) },
                                    variant = QuizlyButtonVariant.SECONDARY,
                                    enabled = index > 0,
                                    tag = "demo_prev"
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Previous")
                                }
                                Text(
                                    text = "$answeredCount/${DEMO_QUESTIONS.size} answered",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    color = palette.textMuted
                                )
                                if (index < DEMO_QUESTIONS.size - 1) {
                                    QuizlyButton(
                                        onClick = { index = (index + 1).coerceAtMost(DEMO_QUESTIONS.size - 1) },
                                        variant = QuizlyButtonVariant.PRIMARY,
                                        tag = "demo_next"
                                    ) {
                                        Text("Next")
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                } else {
                                    QuizlyButton(
                                        onClick = { completed = true },
                                        variant = QuizlyButtonVariant.PRIMARY,
                                        tag = "demo_finish"
                                    ) {
                                        Text("Finish Demo")
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        } else {
                            // Results Hero
                            QuizlyCard(cornerRadius = 24.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    ScoreRing(
                                        percentage = percentage,
                                        size = 104.dp,
                                        label = "$correctCount/${DEMO_QUESTIONS.size}"
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        QuizlyBadge(text = "Sample Demo Result", tone = BadgeTone.ACCENT)
                                        Text(
                                            text = if (percentage >= 75) "Strong mastery!" else "Great practice run!",
                                            style = MaterialTheme.typography.headlineLarge,
                                            color = palette.text
                                        )
                                        Text(
                                            text = "$correctCount correct · ${DEMO_QUESTIONS.size - correctCount} missed · ${formatClock(elapsedSeconds)} elapsed",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                QuizlyButton(
                                    onClick = {
                                        answers.clear()
                                        index = 0
                                        secondsLeft = 240
                                        elapsedSeconds = 0
                                        completed = false
                                    },
                                    variant = QuizlyButtonVariant.SECONDARY,
                                    modifier = Modifier.fillMaxWidth(),
                                    tag = "demo_retry"
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Retry")
                                }
                            }

                            // Sign-up Banner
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
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Column {
                                        Text(
                                            text = "Ready for your real workspace?",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE8EFF3)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Sign in with Google to join live quizzes or generate your own from PDF and PowerPoint decks.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE8EFF3).copy(alpha = 0.85f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("demo_reg_student"),
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White,
                                            onClick = { onRegisterRole(UserRole.STUDENT) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.MenuBook, contentDescription = null, tint = Color(0xFF08131F), modifier = Modifier.size(16.dp))
                                                Text("Student", color = Color(0xFF08131F), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("demo_reg_teacher"),
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xFF021C4F),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                            onClick = { onRegisterRole(UserRole.TEACHER) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.School, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Text("Teacher", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // Explanations
                            DEMO_QUESTIONS.forEachIndexed { idx, q ->
                                val chosen = answers[q.id]
                                val ok = chosen == q.correctAnswer
                                QuizlyCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "Q${idx + 1}. ${q.prompt}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontSize = 14.sp,
                                            color = palette.text,
                                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                                        )
                                        QuizlyBadge(
                                            text = if (ok) "Correct" else "Missed",
                                            tone = if (ok) BadgeTone.SUCCESS else BadgeTone.DANGER,
                                            leadingIcon = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Close
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Your answer: ${chosen ?: "(Skipped)"} · Correct: ${q.correctAnswer}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = palette.border)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(15.dp).padding(top = 2.dp)
                                        )
                                        Text(
                                            text = q.explanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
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
