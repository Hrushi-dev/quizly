package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.UserProfile
import com.example.ui.components.BadgeTone
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlySegmentedControl
import com.example.ui.components.QuizlyTextField
import com.example.ui.theme.QuizlyTheme
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch

@Composable
fun SettingsView(
    profile: UserProfile,
    themePreference: ThemePreference,
    authBusy: Boolean,
    onChangeTheme: (ThemePreference) -> Unit,
    onSaveDisplayName: suspend (String) -> Result<String>,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = QuizlyTheme.palette
    val scope = rememberCoroutineScope()
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var savingName by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Profile Card
        QuizlyCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (profile.photoURL.isNotBlank()) {
                    AsyncImage(
                        model = profile.photoURL,
                        contentDescription = profile.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.dp, palette.border, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accentBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = palette.accent)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        QuizlyBadge(
                            text = profile.userRole.label,
                            tone = BadgeTone.ACCENT
                        )
                    }
                    Text(
                        text = profile.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = palette.border)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuizlyTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 100) nameInput = it },
                    placeholder = "Display Name",
                    cornerRadius = 999.dp,
                    modifier = Modifier.weight(1f)
                )
                QuizlyButton(
                    onClick = {
                        val trimmed = nameInput.trim()
                        if (trimmed.isEmpty() || trimmed == profile.displayName) return@QuizlyButton
                        savingName = true
                        scope.launch {
                            val res = onSaveDisplayName(trimmed)
                            savingName = false
                            onNotify(if (res.isSuccess) "Name updated." else "Could not update name.")
                        }
                    },
                    variant = QuizlyButtonVariant.PRIMARY,
                    loading = savingName,
                    enabled = nameInput.trim().isNotEmpty() && nameInput.trim() != profile.displayName,
                    minHeight = 46.dp,
                    tag = "settings_save_name"
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Save")
                }
            }
        }

        // Theme Card
        QuizlyCard(cornerRadius = 20.dp) {
            Text(
                text = "THEME",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = palette.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            QuizlySegmentedControl(
                options = listOf(
                    ThemePreference.DARK to "Dark",
                    ThemePreference.LIGHT to "Light",
                    ThemePreference.SYSTEM to "Auto"
                ),
                selected = themePreference,
                onSelect = onChangeTheme,
                icons = mapOf(
                    ThemePreference.DARK to Icons.Filled.DarkMode,
                    ThemePreference.LIGHT to Icons.Filled.LightMode,
                    ThemePreference.SYSTEM to Icons.Filled.Computer
                )
            )
        }

        // Sign Out
        QuizlyButton(
            onClick = onSignOut,
            variant = QuizlyButtonVariant.DANGER,
            loading = authBusy,
            modifier = Modifier.fillMaxWidth(),
            tag = "settings_sign_out"
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
            Text("Sign Out", fontWeight = FontWeight.SemiBold)
        }
    }
}
