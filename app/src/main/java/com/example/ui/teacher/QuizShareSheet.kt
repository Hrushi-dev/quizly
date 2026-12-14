package com.example.ui.teacher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.QuizDocument
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import kotlinx.coroutines.delay

fun buildJoinDeepLink(joinCode: String): String =
    "quizly://join?code=${joinCode.trim().uppercase()}"

fun copyTextToClipboard(context: Context, label: String, text: String): Boolean {
    return try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    } catch (_: Exception) {
        false
    }
}

@Composable
fun QuizShareSheet(
    quiz: QuizDocument,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = QuizlyTheme.palette
    val context = LocalContext.current
    var copiedCode by remember { mutableStateOf(false) }
    var copiedLink by remember { mutableStateOf(false) }

    LaunchedEffect(copiedCode) {
        if (copiedCode) {
            delay(1800)
            copiedCode = false
        }
    }

    LaunchedEffect(copiedLink) {
        if (copiedLink) {
            delay(1800)
            copiedLink = false
        }
    }

    val joinUrl = buildJoinDeepLink(quiz.joinCode)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderStrong),
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Share Quiz",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.text
                        )
                        Text(
                            text = quiz.title,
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
                            .testTag("share_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = palette.text
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.bgSecondary)
                            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "6-Character Join Code",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = quiz.joinCode,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            letterSpacing = 7.sp,
                            color = palette.accent,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val timerLabel = if (quiz.timeLimitMinutes > 0) "${quiz.timeLimitMinutes} min timer" else "Untimed"
                        val attemptsLabel = when (quiz.attemptLimit) {
                            0 -> "Unlimited attempts"
                            1 -> "1 attempt"
                            else -> "${quiz.attemptLimit} attempts"
                        }
                        Text(
                            text = "${quiz.questions.size} questions · $timerLabel · $attemptsLabel",
                            fontSize = 12.sp,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuizlyButton(
                            onClick = {
                                if (copyTextToClipboard(context, "QUIZLY Code", quiz.joinCode)) {
                                    copiedCode = true
                                    onNotify("Join code ${quiz.joinCode} copied.")
                                }
                            },
                            variant = QuizlyButtonVariant.SECONDARY,
                            modifier = Modifier.weight(1f),
                            tag = "share_copy_code_btn"
                        ) {
                            Icon(
                                imageVector = if (copiedCode) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = if (copiedCode) palette.success else palette.text,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(if (copiedCode) "Copied" else "Copy Code")
                        }

                        QuizlyButton(
                            onClick = {
                                if (copyTextToClipboard(context, "QUIZLY Link", joinUrl)) {
                                    copiedLink = true
                                    onNotify("Shareable join link copied.")
                                }
                            },
                            variant = QuizlyButtonVariant.SECONDARY,
                            modifier = Modifier.weight(1f),
                            tag = "share_copy_link_btn"
                        ) {
                            Icon(
                                imageVector = if (copiedLink) Icons.Filled.Check else Icons.Filled.Link,
                                contentDescription = null,
                                tint = if (copiedLink) palette.success else palette.text,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(if (copiedLink) "Copied" else "Copy Link")
                        }
                    }

                    QuizlyButton(
                        onClick = {
                            val shareText = "Join \"${quiz.title}\" on QUIZLY with code ${quiz.joinCode}: $joinUrl"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Join ${quiz.title} on QUIZLY")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "Share Quiz Join Link"))
                            }.onFailure {
                                if (copyTextToClipboard(context, "QUIZLY Link", joinUrl)) {
                                    onNotify("Join link copied to clipboard.")
                                }
                            }
                        },
                        variant = QuizlyButtonVariant.PRIMARY,
                        modifier = Modifier.fillMaxWidth(),
                        tag = "share_native_btn"
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Share Join Link", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
