package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InterFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme

@Composable
fun QuizlyCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = QuizlyTheme.palette
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.glowPrimary, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.02f),
                    radius = size.maxDimension * 0.65f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.02f),
                radius = size.maxDimension * 0.65f
            )
            if (palette.glowSecondary != Color.Transparent) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glowSecondary, Color.Transparent),
                        center = Offset(size.width * 0.86f, size.height * 0.09f),
                        radius = size.maxDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.86f, size.height * 0.09f),
                    radius = size.maxDimension * 0.45f
                )
            }
        }
        content()
    }
}

@Composable
fun QuizlyCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderColor: Color = QuizlyTheme.palette.border,
    backgroundColor: Color = QuizlyTheme.palette.surface,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

enum class BadgeTone {
    NEUTRAL,
    ACCENT,
    SUCCESS,
    WARNING,
    DANGER
}

@Composable
fun QuizlyBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    leadingIcon: ImageVector? = null,
    isMono: Boolean = false
) {
    val palette = QuizlyTheme.palette
    val (bg, fg, border) = when (tone) {
        BadgeTone.NEUTRAL -> Triple(palette.bgSecondary, palette.textSecondary, palette.border)
        BadgeTone.ACCENT -> Triple(palette.accentSoft, palette.accent, palette.accentBorder)
        BadgeTone.SUCCESS -> Triple(palette.successSoft, palette.success, palette.success.copy(alpha = 0.25f))
        BadgeTone.WARNING -> Triple(palette.warningSoft, palette.warning, palette.warning.copy(alpha = 0.25f))
        BadgeTone.DANGER -> Triple(palette.dangerSoft, palette.danger, palette.danger.copy(alpha = 0.25f))
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (isMono) JetBrainsMonoFamily else InterFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class QuizlyButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINE,
    GHOST,
    DANGER
}

@Composable
fun QuizlyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: QuizlyButtonVariant = QuizlyButtonVariant.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
    minHeight: Dp = 48.dp,
    horizontalPadding: Dp = 18.dp,
    tag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val palette = QuizlyTheme.palette
    val isActive = enabled && !loading
    val shape = RoundedCornerShape(999.dp)

    val containerModifier = when (variant) {
        QuizlyButtonVariant.PRIMARY -> Modifier
            .background(
                brush = Brush.linearGradient(listOf(palette.ctaFrom, palette.ctaTo)),
                shape = shape
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
        QuizlyButtonVariant.SECONDARY -> Modifier
            .background(palette.surface, shape)
            .border(1.dp, palette.borderStrong, shape)
        QuizlyButtonVariant.OUTLINE -> Modifier
            .background(palette.accentSoft, shape)
            .border(1.dp, palette.accentBorder, shape)
        QuizlyButtonVariant.GHOST -> Modifier
            .background(Color.Transparent, shape)
        QuizlyButtonVariant.DANGER -> Modifier
            .background(palette.dangerSoft, shape)
            .border(1.dp, palette.danger.copy(alpha = 0.30f), shape)
    }

    val contentColor = when (variant) {
        QuizlyButtonVariant.PRIMARY -> palette.ctaText
        QuizlyButtonVariant.SECONDARY -> palette.text
        QuizlyButtonVariant.OUTLINE -> palette.accent
        QuizlyButtonVariant.GHOST -> palette.textSecondary
        QuizlyButtonVariant.DANGER -> palette.danger
    }

    Row(
        modifier = modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .defaultMinSize(minWidth = 48.dp, minHeight = minHeight)
            .clip(shape)
            .then(containerModifier)
            .alpha(if (isActive) 1f else 0.55f)
            .clickable(
                enabled = isActive,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            }
            content()
        }
    }
}

@Composable
fun QuizlyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    cornerRadius: Dp = 14.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val palette = QuizlyTheme.palette
    val shape = RoundedCornerShape(cornerRadius)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(palette.bgSecondary)
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 14.dp, vertical = if (singleLine) 10.dp else 12.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle.copy(color = palette.textMuted)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                cursorBrush = SolidColor(palette.accent),
                textStyle = textStyle.copy(color = palette.text),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailingIcon != null) {
            trailingIcon()
        }
    }
}

@Composable
fun <T> QuizlySegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icons: Map<T, ImageVector> = emptyMap()
) {
    val palette = QuizlyTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(palette.bgSecondary)
            .border(1.dp, palette.border, RoundedCornerShape(999.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (item, label) ->
            val active = item == selected
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) palette.surfaceElevated else Color.Transparent)
                    .then(
                        if (active) Modifier.border(1.dp, palette.borderStrong, RoundedCornerShape(999.dp))
                        else Modifier
                    )
                    .clickable(role = Role.Tab) { onSelect(item) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                icons[item]?.let { icon ->
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) palette.text else palette.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label,
                    color = if (active) palette.text else palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ScoreRing(
    percentage: Int,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    strokeWidth: Dp = 8.dp,
    label: String? = null
) {
    val palette = QuizlyTheme.palette
    val clamped = percentage.coerceIn(0, 100)
    val animatedPct by animateFloatAsState(
        targetValue = clamped.toFloat(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ScoreRingSweep"
    )

    val ringColor = when {
        clamped >= 70 -> palette.success
        clamped >= 45 -> palette.warning
        else -> palette.danger
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = palette.track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = (animatedPct / 100f) * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (size >= 110.dp) 22.sp else 18.sp,
                color = palette.text
            )
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
fun QuizlyEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = QuizlyTheme.palette
    QuizlyCard(
        modifier = modifier,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accentBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(6.dp))
                QuizlyButton(
                    onClick = onAction,
                    variant = QuizlyButtonVariant.PRIMARY,
                    tag = "empty_state_action"
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun DashboardSkeleton(modifier: Modifier = Modifier) {
    val palette = QuizlyTheme.palette
    val transition = rememberInfiniteTransition(label = "SkeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SkeletonAlpha"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .alpha(alpha)
                    .background(palette.surfaceElevated)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
            )
        }
    }
}

@Composable
fun QuizlyToastBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    val palette = QuizlyTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.borderStrong),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = palette.success,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = palette.text
            )
        }
    }
}
