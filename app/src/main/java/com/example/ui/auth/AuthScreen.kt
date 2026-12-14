package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.UserRole
import com.example.ui.components.LandingWorkflowIllustration
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCanvas
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlySegmentedControl
import com.example.ui.components.QuizlyTextField
import com.example.ui.components.StudentWorkflowIllustration
import com.example.ui.components.TeacherWorkflowIllustration
import com.example.ui.guest.GuestDemoScreen
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme

private enum class LandingView {
    LANDING,
    STUDENT,
    TEACHER,
    DEMO
}

private enum class AuthTabMode {
    LOGIN,
    SIGNUP
}

@Composable
fun AuthScreen(
    screenState: AuthScreenState,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onSignInWithGoogle: (UserRole) -> Unit,
    onCompleteOnboarding: (UserRole, String) -> Unit,
    onSwitchGoogleAccount: () -> Unit,
    onClearError: () -> Unit
) {
    val onboardingState = screenState.authState as? AuthUiState.Onboarding

    var view by remember(screenState.pendingJoinCode, screenState.intendedRole) {
        mutableStateOf(
            when {
                screenState.pendingJoinCode != null -> LandingView.STUDENT
                screenState.intendedRole == UserRole.STUDENT -> LandingView.STUDENT
                screenState.intendedRole == UserRole.TEACHER -> LandingView.TEACHER
                else -> LandingView.LANDING
            }
        )
    }
    var authMode by remember { mutableStateOf(AuthTabMode.LOGIN) }

    if (view == LandingView.DEMO && onboardingState == null) {
        GuestDemoScreen(
            isDark = isDark,
            onToggleTheme = onToggleTheme,
            onExit = { view = LandingView.LANDING },
            onRegisterRole = { role ->
                onClearError()
                authMode = AuthTabMode.SIGNUP
                view = if (role == UserRole.STUDENT) LandingView.STUDENT else LandingView.TEACHER
            }
        )
        return
    }

    if (onboardingState != null) {
        var onboardingRole by remember {
            mutableStateOf(
                when {
                    screenState.pendingJoinCode != null -> UserRole.STUDENT
                    screenState.intendedRole != null -> screenState.intendedRole
                    else -> UserRole.TEACHER
                }
            )
        }
        var displayName by remember(onboardingState.initialDisplayName) {
            mutableStateOf(onboardingState.initialDisplayName)
        }

        QuizlyTheme(role = onboardingRole, isDark = isDark) {
            val palette = QuizlyTheme.palette
            QuizlyCanvas {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandMarkHeader()
                        ThemeToggleIconButton(isDark = isDark, onToggleTheme = onToggleTheme)
                    }

                    Spacer(modifier = Modifier.weight(1f, fill = true))

                    QuizlyCard(
                        modifier = Modifier.widthIn(max = 460.dp),
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .align(Alignment.CenterHorizontally)
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .border(1.dp, palette.accentBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.HowToReg, contentDescription = null, tint = palette.accent)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Choose your role",
                            style = MaterialTheme.typography.displayMedium,
                            color = palette.text,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = onboardingState.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )

                        if (!screenState.authError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorCallout(screenState.authError)
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RoleChoiceTile(
                                label = "Student",
                                icon = Icons.Filled.MenuBook,
                                selected = onboardingRole == UserRole.STUDENT,
                                onClick = { onboardingRole = UserRole.STUDENT },
                                modifier = Modifier.weight(1f).testTag("onboarding_role_student")
                            )
                            RoleChoiceTile(
                                label = "Teacher",
                                icon = Icons.Filled.School,
                                selected = onboardingRole == UserRole.TEACHER,
                                onClick = { onboardingRole = UserRole.TEACHER },
                                modifier = Modifier.weight(1f).testTag("onboarding_role_teacher")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Your Name",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        QuizlyTextField(
                            value = displayName,
                            onValueChange = { if (it.length <= 100) displayName = it },
                            placeholder = "Full name",
                            modifier = Modifier.testTag("onboarding_name_input")
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        QuizlyButton(
                            onClick = { onCompleteOnboarding(onboardingRole, displayName) },
                            variant = QuizlyButtonVariant.PRIMARY,
                            enabled = displayName.isNotBlank(),
                            loading = screenState.authBusy,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "onboarding_continue_btn"
                        ) {
                            Text("Continue", fontWeight = FontWeight.SemiBold)
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        QuizlyButton(
                            onClick = onSwitchGoogleAccount,
                            variant = QuizlyButtonVariant.GHOST,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "onboarding_switch_account"
                        ) {
                            Text("Switch Google account")
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f, fill = true))
                }
            }
        }
        return
    }

    if (view == LandingView.STUDENT || view == LandingView.TEACHER) {
        val role = if (view == LandingView.STUDENT) UserRole.STUDENT else UserRole.TEACHER
        val isStudent = role == UserRole.STUDENT
        BackHandler {
            onClearError()
            view = LandingView.LANDING
        }

        QuizlyTheme(role = role, isDark = isDark) {
            val palette = QuizlyTheme.palette
            QuizlyCanvas {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuizlyButton(
                            onClick = {
                                onClearError()
                                view = LandingView.LANDING
                            },
                            variant = QuizlyButtonVariant.SECONDARY,
                            minHeight = 40.dp,
                            horizontalPadding = 14.dp,
                            tag = "portal_back_roles"
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Roles", fontSize = 13.sp)
                        }

                        BrandMarkHeader()
                        ThemeToggleIconButton(isDark = isDark, onToggleTheme = onToggleTheme)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Column(
                        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (isStudent && !screenState.pendingJoinCode.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accentSoft)
                                    .border(1.dp, palette.accentBorder, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Join Code:", fontSize = 12.sp, color = palette.text)
                                Text(
                                    text = screenState.pendingJoinCode,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        QuizlyBadge(
                            text = if (isStudent) "Student Portal" else "Educator Studio",
                            tone = com.example.ui.components.BadgeTone.ACCENT,
                            leadingIcon = if (isStudent) Icons.Filled.MenuBook else Icons.Filled.School
                        )

                        Text(
                            text = buildAnnotatedString {
                                if (isStudent) {
                                    append("Learn. Test. ")
                                    withStyle(
                                        SpanStyle(
                                            fontStyle = FontStyle.Italic,
                                            textDecoration = TextDecoration.Underline
                                        )
                                    ) {
                                        append("Improve.")
                                    }
                                } else {
                                    append("Teach with ")
                                    withStyle(
                                        SpanStyle(
                                            fontStyle = FontStyle.Italic,
                                            textDecoration = TextDecoration.Underline
                                        )
                                    ) {
                                        append("clarity.")
                                    }
                                }
                            },
                            fontFamily = CormorantGaramondFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 36.sp,
                            lineHeight = 40.sp,
                            color = palette.text,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (isStudent) {
                                "Enter a 6-character code, complete timed quizzes, and track your mastery."
                            } else {
                                "Turn lecture slides into live assessments and understand class performance."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 310.dp)
                        )

                        if (isStudent) {
                            StudentWorkflowIllustration()
                        } else {
                            TeacherWorkflowIllustration()
                        }

                        QuizlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(20.dp)) {
                            QuizlySegmentedControl(
                                options = listOf(
                                    AuthTabMode.LOGIN to "Sign In",
                                    AuthTabMode.SIGNUP to "Create Account"
                                ),
                                selected = authMode,
                                onSelect = { authMode = it }
                            )

                            if (!screenState.authError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                ErrorCallout(screenState.authError)
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            QuizlyButton(
                                onClick = { onSignInWithGoogle(role) },
                                variant = QuizlyButtonVariant.PRIMARY,
                                loading = screenState.authBusy,
                                modifier = Modifier.fillMaxWidth(),
                                tag = "google_signin_role_btn"
                            ) {
                                Text(
                                    text = "Continue as ${role.label}",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.success,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Google Sign-In · Role-protected workspace",
                                    fontSize = 11.sp,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
        return
    }

    // Shared Neutral Landing Page
    QuizlyTheme(role = null, isDark = isDark) {
        val palette = QuizlyTheme.palette
        QuizlyCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.size(48.dp))
                    BrandMarkHeader()
                    ThemeToggleIconButton(isDark = isDark, onToggleTheme = onToggleTheme)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (!screenState.pendingJoinCode.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.accentBorder),
                            onClick = { view = LandingView.STUDENT }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Quiz code ready:", fontSize = 12.sp, color = palette.text)
                                Text(
                                    text = screenState.pendingJoinCode,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Official QUIZLY Brand Banner
                    Surface(
                        modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        shadowElevation = 6.dp
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_quizly_banner),
                            contentDescription = "QUIZLY Official Logo",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = buildAnnotatedString {
                                append("One platform.\n")
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.SemiBold,
                                        fontStyle = FontStyle.Italic
                                    )
                                ) {
                                    append("Built for both sides.")
                                }
                            },
                            fontFamily = CormorantGaramondFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 36.sp,
                            lineHeight = 40.sp,
                            color = palette.text,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Teachers craft AI assessments. Students join and master every topic.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 320.dp)
                        )
                    }

                    LandingWorkflowIllustration()

                    // Role Entry Cards: Student (Arctic Dark) & Teacher (Deep Navy + Crimson)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("landing_student_card"),
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF0D1D2D),
                            border = BorderStroke(1.dp, Color(0xFF5F7F98).copy(alpha = 0.4f)),
                            onClick = {
                                onClearError()
                                view = LandingView.STUDENT
                            }
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF2E4F6B).copy(alpha = 0.45f))
                                            .border(1.dp, Color(0xFFA9BDC9).copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = Color(0xFFA9BDC9), modifier = Modifier.size(20.dp))
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFFA9BDC9), modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Student", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFE8EFF3))
                                Text("Join & review scores", fontSize = 12.sp, color = Color(0xFFA9BDC9))
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("landing_teacher_card"),
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF021C4F),
                            border = BorderStroke(1.dp, Color(0xFFC50337).copy(alpha = 0.45f)),
                            onClick = {
                                onClearError()
                                view = LandingView.TEACHER
                            }
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFC50337).copy(alpha = 0.25f))
                                            .border(1.dp, Color(0xFFC50337).copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.School, contentDescription = null, tint = Color(0xFFF4F6FB), modifier = Modifier.size(20.dp))
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFFF03E66), modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Teacher", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFF4F6FB))
                                Text("Create & analyze", fontSize = 12.sp, color = Color(0xFFBDCAE2))
                            }
                        }
                    }

                    // Explore Demo CTA
                    QuizlyButton(
                        onClick = { view = LandingView.DEMO },
                        variant = QuizlyButtonVariant.SECONDARY,
                        modifier = Modifier.fillMaxWidth(),
                        tag = "landing_explore_demo"
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Explore Demo", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun BrandMarkHeader() {
    val palette = QuizlyTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.img_quizly_mark),
            contentDescription = "QUIZLY",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(7.dp))
        )
        Text(
            text = "QUIZLY",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 3.sp,
            color = palette.text
        )
    }
}

@Composable
private fun ThemeToggleIconButton(isDark: Boolean, onToggleTheme: () -> Unit) {
    val palette = QuizlyTheme.palette
    Surface(
        modifier = Modifier
            .size(44.dp)
            .testTag("theme_toggle_btn"),
        shape = CircleShape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderStrong),
        onClick = onToggleTheme
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = "Toggle color theme",
                tint = palette.text,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun RoleChoiceTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = QuizlyTheme.palette
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 96.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) palette.accentSoft else palette.bgSecondary,
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.text)
        }
    }
}

@Composable
private fun ErrorCallout(message: String) {
    val palette = QuizlyTheme.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.dangerSoft)
            .border(1.dp, palette.danger.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.danger
        )
    }
}
