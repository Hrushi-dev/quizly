package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AiQuizRepository
import com.example.data.AuthRepository
import com.example.data.QuizRepository
import com.example.firebase.configureAppCheck
import com.example.model.UserRole
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthUiState
import com.example.ui.auth.AuthViewModel
import com.example.ui.components.QuizlyCanvas
import com.example.ui.components.QuizlyToastBanner
import com.example.ui.student.StudentDashboardScreen
import com.example.ui.student.StudentViewModel
import com.example.ui.teacher.TeacherDashboardScreen
import com.example.ui.teacher.TeacherViewModel
import com.example.ui.theme.QuizlyTheme
import com.example.ui.theme.ThemePreference
import com.example.ui.theme.ThemePreferencesRepository
import com.example.ui.theme.resolveIsDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var authViewModelRef: AuthViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mandatory Firebase App Check initialization before other Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val initialJoinCode = extractJoinCodeFromIntent(intent)

        setContent {
            val context = LocalContext.current
            val appContext = context.applicationContext
            val scope = rememberCoroutineScope()

            val themePrefsRepo = remember { ThemePreferencesRepository(appContext) }
            val themePref by themePrefsRepo.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.DARK
            )
            val isDark = resolveIsDark(themePref)

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            val authRepo = remember { AuthRepository(appContext) }
            val quizRepo = remember { QuizRepository(appContext) }
            val aiRepo = remember { AiQuizRepository() }

            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(
                    authRepository = authRepo,
                    initialJoinCode = initialJoinCode
                )
            )
            authViewModelRef = authViewModel

            LaunchedEffect(Unit) {
                authViewModel.tryAutoSignIn(context)
            }

            val authScreenState by authViewModel.uiState.collectAsStateWithLifecycle()

            var toastMessage by remember { mutableStateOf<String?>(null) }
            val notify: (String) -> Unit = { message ->
                toastMessage = message
            }

            LaunchedEffect(toastMessage) {
                if (toastMessage != null) {
                    delay(3200)
                    toastMessage = null
                }
            }

            val activeRole = (authScreenState.authState as? AuthUiState.Authenticated)?.profile?.userRole

            QuizlyTheme(role = activeRole, isDark = isDark) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val state = authScreenState.authState) {
                        is AuthUiState.Loading -> {
                            QuizlyLoadingSplash()
                        }

                        is AuthUiState.Unauthenticated,
                        is AuthUiState.Onboarding -> {
                            AuthScreen(
                                screenState = authScreenState,
                                isDark = isDark,
                                onToggleTheme = {
                                    val next = if (isDark) ThemePreference.LIGHT else ThemePreference.DARK
                                    scope.launch { themePrefsRepo.setThemePreference(next) }
                                },
                                onSignInWithGoogle = { role: UserRole ->
                                    authViewModel.signInWithGoogleForRole(context, role)
                                },
                                onCompleteOnboarding = { role: UserRole, displayName: String ->
                                    authViewModel.completeOnboarding(role, displayName)
                                },
                                onSwitchGoogleAccount = {
                                    authViewModel.signOut(context)
                                },
                                onClearError = { authViewModel.clearAuthError() }
                            )
                        }

                        is AuthUiState.Authenticated -> {
                            val profile = state.profile
                            key(profile.uid, profile.role) {
                                if (profile.userRole == UserRole.TEACHER) {
                                    val teacherViewModel: TeacherViewModel = viewModel(
                                        key = "teacher_${profile.uid}",
                                        factory = TeacherViewModel.Factory(
                                            profile = profile,
                                            quizRepository = quizRepo,
                                            aiQuizRepository = aiRepo
                                        )
                                    )
                                    val teacherState by teacherViewModel.uiState.collectAsStateWithLifecycle()

                                    TeacherDashboardScreen(
                                        profile = profile,
                                        uiState = teacherState,
                                        isDark = isDark,
                                        themePreference = themePref,
                                        authBusy = authScreenState.authBusy,
                                        onChangeTheme = { pref ->
                                            scope.launch { themePrefsRepo.setThemePreference(pref) }
                                        },
                                        onToggleTheme = {
                                            val next = if (isDark) ThemePreference.LIGHT else ThemePreference.DARK
                                            scope.launch { themePrefsRepo.setThemePreference(next) }
                                        },
                                        onSaveDisplayName = { name -> authViewModel.updateDisplayName(name) },
                                        onSignOut = { authViewModel.signOut(context) },
                                        onStartNewQuizGenerator = { teacherViewModel.startNewQuizGenerator() },
                                        onSetEditingDraft = { draft -> teacherViewModel.setEditingDraft(draft) },
                                        onOpenQuizForEdit = { quiz -> teacherViewModel.openQuizForEdit(quiz) },
                                        onGenerateDraft = { uri, notes, count, diff, qType ->
                                            teacherViewModel.generateQuizDraft(context, uri, notes, count, diff, qType)
                                        },
                                        onRegenerateQuestion = { draft, q ->
                                            teacherViewModel.regenerateSingleQuestion(draft, q)
                                        },
                                        onSaveQuiz = { draft, publish, onComplete ->
                                            teacherViewModel.saveQuiz(draft, publish, onComplete)
                                        },
                                        onDeleteQuiz = { quiz, onComplete ->
                                            teacherViewModel.deleteQuiz(quiz, onComplete)
                                        },
                                        onSelectAnalyticsQuiz = { quizId ->
                                            teacherViewModel.selectAnalyticsQuiz(quizId)
                                        },
                                        attemptsForQuiz = { quizId ->
                                            teacherViewModel.attemptsForQuiz(quizId)
                                        },
                                        onNotify = notify
                                    )
                                } else {
                                    val studentViewModel: StudentViewModel = viewModel(
                                        key = "student_${profile.uid}",
                                        factory = StudentViewModel.Factory(
                                            studentProfile = profile,
                                            quizRepository = quizRepo,
                                            aiQuizRepository = aiRepo,
                                            initialJoinCode = authScreenState.pendingJoinCode
                                        )
                                    )
                                    val studentState by studentViewModel.uiState.collectAsStateWithLifecycle()

                                    LaunchedEffect(authScreenState.pendingJoinCode) {
                                        val code = authScreenState.pendingJoinCode
                                        if (!code.isNullOrBlank()) {
                                            studentViewModel.lookupJoinCode(code) {
                                                authViewModel.clearPendingJoinCode()
                                            }
                                        }
                                    }

                                    StudentDashboardScreen(
                                        profile = profile,
                                        uiState = studentState,
                                        isDark = isDark,
                                        themePreference = themePref,
                                        authBusy = authScreenState.authBusy,
                                        onChangeTheme = { pref ->
                                            scope.launch { themePrefsRepo.setThemePreference(pref) }
                                        },
                                        onToggleTheme = {
                                            val next = if (isDark) ThemePreference.LIGHT else ThemePreference.DARK
                                            scope.launch { themePrefsRepo.setThemePreference(next) }
                                        },
                                        onSaveDisplayName = { name -> authViewModel.updateDisplayName(name) },
                                        onSignOut = { authViewModel.signOut(context) },
                                        onCodeChanged = { raw -> studentViewModel.onCodeInputChanged(raw) },
                                        onClearCode = { studentViewModel.clearFoundAndCode() },
                                        onLookupCode = { code -> studentViewModel.lookupJoinCode(code) },
                                        onStartQuiz = { quiz -> studentViewModel.startQuiz(quiz) },
                                        onExitRunner = { studentViewModel.exitActiveQuiz() },
                                        onSubmitQuiz = { quiz, ordered, answers, secs, onDone ->
                                            studentViewModel.submitQuizAnswers(quiz, ordered, answers, secs, onDone)
                                        },
                                        onSelectAttempt = { att -> studentViewModel.selectAttemptForReview(att) },
                                        onNotify = notify
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !toastMessage.isNullOrBlank(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = 86.dp, start = 20.dp, end = 20.dp)
                    ) {
                        QuizlyToastBanner(message = toastMessage.orEmpty())
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val deepCode = extractJoinCodeFromIntent(intent)
        if (!deepCode.isNullOrBlank()) {
            authViewModelRef?.setPendingJoinCode(deepCode)
        }
    }

    private fun extractJoinCodeFromIntent(intent: Intent?): String? {
        val data: Uri = intent?.data ?: return null
        val fromQuery = data.getQueryParameter("code")
        val candidate = fromQuery ?: data.lastPathSegment
        val clean = candidate.orEmpty().trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        return if (clean.length == 6) clean else null
    }
}

@Composable
private fun QuizlyLoadingSplash() {
    val palette = QuizlyTheme.palette
    QuizlyCanvas {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF111113))
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_quizly_mark),
                    contentDescription = "QUIZLY",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "QUIZLY",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = palette.text
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = palette.accent
                )
                Text(
                    text = "Loading workspace...",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary
                )
            }
        }
    }
}
