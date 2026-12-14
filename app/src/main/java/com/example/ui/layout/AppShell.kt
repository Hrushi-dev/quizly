package com.example.ui.layout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.QuizlyBadge
import com.example.ui.components.QuizlyCanvas
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.QuizlyTheme

data class NavTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isCenterAction: Boolean = false
)

@Composable
fun AppShell(
    profile: UserProfile,
    tabs: List<NavTabItem>,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    title: String? = null,
    greeting: String? = null,
    headerRight: (@Composable RowScope.() -> Unit)? = null,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = QuizlyTheme.palette
    val isTeacher = profile.userRole == UserRole.TEACHER
    val firstName = profile.displayName.trim().split(Regex("\\s+")).firstOrNull()
        ?.uppercase()?.ifBlank { "USER" } ?: "USER"

    QuizlyCanvas {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 720.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = palette.navBg,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Image(
                            painter = painterResource(R.drawable.img_quizly_mark),
                            contentDescription = "QUIZLY",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp))
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        tabs.forEach { tab ->
                            val selected = activeTab == tab.id
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab.id) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.text,
                                    indicatorColor = palette.navSurface,
                                    unselectedIconColor = palette.navMuted,
                                    unselectedTextColor = palette.navMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Header
                        if (isTeacher) {
                            Surface(color = palette.navBg, tonalElevation = 0.dp) {
                                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.img_quizly_mark),
                                                contentDescription = "QUIZLY",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                                            )
                                            Text(
                                                text = "QUIZLY",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.2.sp,
                                                color = palette.text
                                            )
                                            QuizlyBadge(text = "Educator Studio", tone = BadgeTone.ACCENT)
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            headerRight?.invoke(this)
                                            ThemeIconButton(isDark = isDark, onToggleTheme = onToggleTheme)
                                        }
                                    }
                                    HorizontalDivider(color = palette.border)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!greeting.isNullOrBlank()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$greeting,",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = firstName,
                                            fontFamily = CormorantGaramondFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 26.sp,
                                            letterSpacing = 0.6.sp,
                                            color = palette.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.img_quizly_mark),
                                            contentDescription = "QUIZLY",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                        Text(
                                            text = title.orEmpty(),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    headerRight?.invoke(this)
                                    ThemeIconButton(isDark = isDark, onToggleTheme = onToggleTheme)
                                }
                            }
                        }

                        // Content area
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = if (isTeacher) 980.dp else 660.dp)
                                    .fillMaxSize()
                            ) {
                                content()
                            }
                        }
                    }

                    // Floating Pill Bottom Navigation Dock on Compact/Medium screens
                    if (!isExpanded) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .widthIn(max = 440.dp)
                                .fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.navBg,
                                border = BorderStroke(1.dp, palette.borderStrong),
                                shadowElevation = 12.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tabs.forEach { tab ->
                                        val isActive = activeTab == tab.id
                                        if (tab.isCenterAction) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(listOf(palette.ctaFrom, palette.ctaTo))
                                                    )
                                                    .then(
                                                        if (isActive) Modifier.border(2.dp, palette.accentBorder, CircleShape)
                                                        else Modifier
                                                    )
                                                    .clickable { onSelectTab(tab.id) }
                                                    .testTag("nav_tab_${tab.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    tint = palette.ctaText,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 46.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (isActive) palette.navSurface else Color.Transparent)
                                                    .clickable { onSelectTab(tab.id) }
                                                    .padding(vertical = 6.dp)
                                                    .testTag("nav_tab_${tab.id}"),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                            ) {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    tint = if (isActive) palette.text else palette.navMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = tab.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isActive) palette.text else palette.navMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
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
    }
}

@Composable
private fun ThemeIconButton(isDark: Boolean, onToggleTheme: () -> Unit) {
    val palette = QuizlyTheme.palette
    Surface(
        modifier = Modifier
            .size(42.dp)
            .testTag("shell_theme_toggle"),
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
