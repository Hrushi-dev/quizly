package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InterFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme

@Composable
fun LandingWorkflowIllustration(modifier: Modifier = Modifier) {
    val palette = QuizlyTheme.palette
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(360f / 156f)
    ) {
        val sx = size.width / 360f
        val sy = size.height / 156f

        // Subtle dual ambient halos (Crimson left, Arctic Blue right)
        drawOval(
            color = Color(0xFFC50337).copy(alpha = 0.10f),
            topLeft = Offset(22f * sx, 34f * sy),
            size = Size(140f * sx, 88f * sy)
        )
        drawOval(
            color = Color(0xFF5F7F98).copy(alpha = 0.14f),
            topLeft = Offset(192f * sx, 32f * sy),
            size = Size(152f * sx, 92f * sy)
        )

        // Tilted back card (Teacher Source Deck)
        rotate(degrees = -5f, pivot = Offset(22f * sx, 30f * sy)) {
            drawRoundRect(
                color = Color(0xFF021C4F).copy(alpha = 0.55f),
                topLeft = Offset(16f * sx, 30f * sy),
                size = Size(82f * sx, 94f * sy),
                cornerRadius = CornerRadius(12f * sx, 12f * sx)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(16f * sx, 30f * sy),
                size = Size(82f * sx, 94f * sy),
                cornerRadius = CornerRadius(12f * sx, 12f * sx),
                style = Stroke(width = 1.2f * sx)
            )
        }

        // Front Teacher Deck card
        drawRoundRect(
            color = Color(0xFF021C4F),
            topLeft = Offset(28f * sx, 24f * sy),
            size = Size(86f * sx, 98f * sy),
            cornerRadius = CornerRadius(13f * sx, 13f * sx)
        )
        drawRoundRect(
            color = Color(0xFFF4F6FB).copy(alpha = 0.22f),
            topLeft = Offset(28f * sx, 24f * sy),
            size = Size(86f * sx, 98f * sy),
            cornerRadius = CornerRadius(13f * sx, 13f * sx),
            style = Stroke(width = 1.25f * sx)
        )

        // PDF & PPT pills
        drawRoundRect(
            color = Color(0xFFC50337),
            topLeft = Offset(39f * sx, 36f * sy),
            size = Size(30f * sx, 13f * sy),
            cornerRadius = CornerRadius(4.5f * sx, 4.5f * sx)
        )
        val pdfLayout = textMeasurer.measure(
            text = "PDF",
            style = TextStyle(
                color = Color.White,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFamily
            )
        )
        drawText(
            pdfLayout,
            topLeft = Offset(39f * sx + (30f * sx - pdfLayout.size.width) / 2f, 36f * sy + (13f * sy - pdfLayout.size.height) / 2f)
        )

        drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(73f * sx, 36f * sy),
            size = Size(29f * sx, 13f * sy),
            cornerRadius = CornerRadius(4.5f * sx, 4.5f * sx)
        )
        val pptLayout = textMeasurer.measure(
            text = "PPT",
            style = TextStyle(
                color = Color(0xFFBDCAE2),
                fontSize = 7.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = JetBrainsMonoFamily
            )
        )
        drawText(
            pptLayout,
            topLeft = Offset(73f * sx + (29f * sx - pptLayout.size.width) / 2f, 36f * sy + (13f * sy - pptLayout.size.height) / 2f)
        )

        // Text lines + Join Code pill
        drawRoundRect(Color(0xFFF4F6FB).copy(alpha = 0.82f), Offset(39f * sx, 58f * sy), Size(60f * sx, 5f * sy), CornerRadius(2.5f * sx))
        drawRoundRect(Color(0xFF8397BE).copy(alpha = 0.65f), Offset(39f * sx, 69f * sy), Size(48f * sx, 4f * sy), CornerRadius(2f * sx))
        drawRoundRect(Color(0xFF8397BE).copy(alpha = 0.45f), Offset(39f * sx, 78f * sy), Size(54f * sx, 4f * sy), CornerRadius(2f * sx))

        drawRoundRect(
            color = Color(0xFFC50337).copy(alpha = 0.22f),
            topLeft = Offset(39f * sx, 94f * sy),
            size = Size(62f * sx, 16f * sy),
            cornerRadius = CornerRadius(5f * sx)
        )
        drawRoundRect(
            color = Color(0xFFC50337).copy(alpha = 0.55f),
            topLeft = Offset(39f * sx, 94f * sy),
            size = Size(62f * sx, 16f * sy),
            cornerRadius = CornerRadius(5f * sx),
            style = Stroke(1f * sx)
        )
        val codeLayout = textMeasurer.measure(
            text = "QZ84K2",
            style = TextStyle(
                color = Color(0xFFF4F6FB),
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFamily
            )
        )
        drawText(
            codeLayout,
            topLeft = Offset(39f * sx + (62f * sx - codeLayout.size.width) / 2f, 94f * sy + (16f * sy - codeLayout.size.height) / 2f)
        )

        // Center Connector Arrow
        val arrowPath = Path().apply {
            moveTo(126f * sx, 73f * sy)
            lineTo(152f * sx, 73f * sy)
            moveTo(152f * sx, 73f * sy)
            lineTo(146f * sx, 67.5f * sy)
            moveTo(152f * sx, 73f * sy)
            lineTo(146f * sx, 78.5f * sy)
        }
        drawPath(
            path = arrowPath,
            color = palette.textSecondary,
            style = Stroke(width = 1.75f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Right Student Quiz Card
        drawRoundRect(Color(0xFF0D1D2D), Offset(164f * sx, 16f * sy), Size(158f * sx, 114f * sy), CornerRadius(16f * sx))
        drawRoundRect(
            color = Color(0xFFA9BDC9).copy(alpha = 0.28f),
            topLeft = Offset(164f * sx, 16f * sy),
            size = Size(158f * sx, 114f * sy),
            cornerRadius = CornerRadius(16f * sx),
            style = Stroke(1.25f * sx)
        )
        drawRoundRect(Color(0xFF5F7F98), Offset(178f * sx, 28f * sy), Size(38f * sx, 5f * sy), CornerRadius(2.5f * sx))
        drawRoundRect(Color(0xFF16314A), Offset(276f * sx, 27f * sy), Size(30f * sx, 7f * sy), CornerRadius(3.5f * sx))
        drawRoundRect(Color(0xFFE8EFF3).copy(alpha = 0.9f), Offset(178f * sx, 40f * sy), Size(122f * sx, 5.5f * sy), CornerRadius(2.75f * sx))
        drawRoundRect(Color(0xFFA9BDC9).copy(alpha = 0.55f), Offset(178f * sx, 50f * sy), Size(90f * sx, 4.5f * sy), CornerRadius(2.25f * sx))

        // Option 1
        drawRoundRect(Color(0xFF16314A).copy(alpha = 0.65f), Offset(178f * sx, 64f * sy), Size(126f * sx, 15f * sy), CornerRadius(6f * sx))
        drawCircle(Color(0xFF5F7F98), radius = 3f * sx, center = Offset(188f * sx, 71.5f * sy), style = Stroke(1.2f * sx))
        drawRoundRect(Color(0xFFA9BDC9).copy(alpha = 0.6f), Offset(196f * sx, 69.5f * sy), Size(60f * sx, 4f * sy), CornerRadius(2f * sx))

        // Option 2 (selected)
        drawRoundRect(Color(0xFF2E4F6B), Offset(178f * sx, 84f * sy), Size(126f * sx, 16f * sy), CornerRadius(6f * sx))
        drawRoundRect(Color(0xFFA9BDC9).copy(alpha = 0.55f), Offset(178f * sx, 84f * sy), Size(126f * sx, 16f * sy), CornerRadius(6f * sx), style = Stroke(1.1f * sx))
        drawCircle(Color(0xFFE8EFF3), radius = 3.4f * sx, center = Offset(188f * sx, 92f * sy))
        drawRoundRect(Color(0xFFE8EFF3), Offset(196f * sx, 90f * sy), Size(76f * sx, 4f * sy), CornerRadius(2f * sx))

        // Option 3
        drawRoundRect(Color(0xFF16314A).copy(alpha = 0.5f), Offset(178f * sx, 105f * sy), Size(126f * sx, 14f * sy), CornerRadius(6f * sx))
        drawCircle(Color(0xFF5F7F98), radius = 3f * sx, center = Offset(188f * sx, 112f * sy), style = Stroke(1.2f * sx))
        drawRoundRect(Color(0xFFA9BDC9).copy(alpha = 0.45f), Offset(196f * sx, 110f * sy), Size(48f * sx, 4f * sy), CornerRadius(2f * sx))

        // Floating Score Badge
        drawRoundRect(Color(0xFF08131F), Offset(292f * sx, 94f * sy), Size(50f * sx, 46f * sy), CornerRadius(14f * sx))
        drawRoundRect(Color(0xFFA9BDC9).copy(alpha = 0.5f), Offset(292f * sx, 94f * sy), Size(50f * sx, 46f * sy), CornerRadius(14f * sx), style = Stroke(1.3f * sx))
        drawCircle(Color(0xFFE8EFF3).copy(alpha = 0.16f), radius = 10f * sx, center = Offset(317f * sx, 112f * sy), style = Stroke(2.4f * sx))
        drawArc(
            color = Color(0xFFA9BDC9),
            startAngle = -90f,
            sweepAngle = 320f,
            useCenter = false,
            topLeft = Offset(307f * sx, 102f * sy),
            size = Size(20f * sx, 20f * sy),
            style = Stroke(width = 2.4f * sx, cap = StrokeCap.Round)
        )
        val pctLayout = textMeasurer.measure(
            text = "94%",
            style = TextStyle(
                color = Color(0xFFE8EFF3),
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFamily
            )
        )
        drawText(
            pctLayout,
            topLeft = Offset(317f * sx - pctLayout.size.width / 2f, 125f * sy)
        )
    }
}

@Composable
fun StudentWorkflowIllustration(modifier: Modifier = Modifier) {
    val palette = QuizlyTheme.palette
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 300.dp)
            .aspectRatio(300f / 104f)
    ) {
        val sx = size.width / 300f
        val sy = size.height / 104f

        // Join Code card
        drawRoundRect(palette.surface, Offset(8f * sx, 20f * sy), Size(116f * sx, 62f * sy), CornerRadius(14f * sx))
        drawRoundRect(palette.borderStrong, Offset(8f * sx, 20f * sy), Size(116f * sx, 62f * sy), CornerRadius(14f * sx), style = Stroke(1.2f * sx))

        val labelLayout = textMeasurer.measure(
            text = "JOIN CODE",
            style = TextStyle(color = palette.textMuted, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
        )
        drawText(labelLayout, topLeft = Offset(20f * sx, 27f * sy))

        listOf("Q", "Z", "8", "4").forEachIndexed { idx, ch ->
            val left = (20f + idx * 24f) * sx
            drawRoundRect(palette.bgSecondary, Offset(left, 44f * sy), Size(20f * sx, 26f * sy), CornerRadius(6f * sx))
            drawRoundRect(palette.accentBorder, Offset(left, 44f * sy), Size(20f * sx, 26f * sy), CornerRadius(6f * sx), style = Stroke(1f * sx))
            val chLayout = textMeasurer.measure(
                text = ch,
                style = TextStyle(color = palette.text, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily)
            )
            drawText(
                chLayout,
                topLeft = Offset(left + (20f * sx - chLayout.size.width) / 2f, 44f * sy + (26f * sy - chLayout.size.height) / 2f)
            )
        }

        // Arrow
        val arrowPath = Path().apply {
            moveTo(134f * sx, 51f * sy)
            lineTo(152f * sx, 51f * sy)
            moveTo(152f * sx, 51f * sy)
            lineTo(147f * sx, 46.5f * sy)
            moveTo(152f * sx, 51f * sy)
            lineTo(147f * sx, 55.5f * sy)
        }
        drawPath(arrowPath, palette.accent, style = Stroke(1.75f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Active Quiz Card
        drawRoundRect(palette.surface, Offset(162f * sx, 12f * sy), Size(126f * sx, 78f * sy), CornerRadius(14f * sx))
        drawRoundRect(palette.borderStrong, Offset(162f * sx, 12f * sy), Size(126f * sx, 78f * sy), CornerRadius(14f * sx), style = Stroke(1.2f * sx))
        drawRoundRect(palette.text.copy(alpha = 0.85f), Offset(174f * sx, 24f * sy), Size(76f * sx, 5f * sy), CornerRadius(2.5f * sx))

        drawRoundRect(Color(0xFF2E4F6B), Offset(174f * sx, 36f * sy), Size(100f * sx, 14f * sy), CornerRadius(5f * sx))
        drawRoundRect(Color(0xFFA9BDC9).copy(alpha = 0.5f), Offset(174f * sx, 36f * sy), Size(100f * sx, 14f * sy), CornerRadius(5f * sx), style = Stroke(1f * sx))
        drawCircle(Color(0xFFE8EFF3), radius = 3f * sx, center = Offset(183f * sx, 43f * sy))
        drawRoundRect(Color(0xFFE8EFF3), Offset(191f * sx, 41f * sy), Size(54f * sx, 4f * sy), CornerRadius(2f * sx))

        drawRoundRect(palette.bgSecondary, Offset(174f * sx, 55f * sy), Size(100f * sx, 13f * sy), CornerRadius(5f * sx))
        drawCircle(palette.textMuted, radius = 2.5f * sx, center = Offset(183f * sx, 61.5f * sy), style = Stroke(1.1f * sx))
        drawRoundRect(palette.textMuted.copy(alpha = 0.6f), Offset(191f * sx, 59.5f * sy), Size(46f * sx, 3.5f * sy), CornerRadius(1.75f * sx))
        drawRoundRect(palette.success.copy(alpha = 0.8f), Offset(174f * sx, 74f * sy), Size(44f * sx, 4f * sy), CornerRadius(2f * sx))
    }
}

@Composable
fun TeacherWorkflowIllustration(modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 300.dp)
            .aspectRatio(300f / 104f)
    ) {
        val sx = size.width / 300f
        val sy = size.height / 104f

        // Left PPTX card
        drawRoundRect(Color(0xFF021C4F), Offset(10f * sx, 18f * sy), Size(92f * sx, 68f * sy), CornerRadius(13f * sx))
        drawRoundRect(Color(0xFFF4F6FB).copy(alpha = 0.22f), Offset(10f * sx, 18f * sy), Size(92f * sx, 68f * sy), CornerRadius(13f * sx), style = Stroke(1.2f * sx))
        drawRoundRect(Color(0xFFC50337), Offset(22f * sx, 29f * sy), Size(28f * sx, 12f * sy), CornerRadius(4f * sx))
        val pptxLayout = textMeasurer.measure(
            text = "PPTX",
            style = TextStyle(color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily)
        )
        drawText(pptxLayout, topLeft = Offset(22f * sx + (28f * sx - pptxLayout.size.width) / 2f, 29f * sy + (12f * sy - pptxLayout.size.height) / 2f))
        drawRoundRect(Color(0xFFF4F6FB).copy(alpha = 0.85f), Offset(22f * sx, 48f * sy), Size(64f * sx, 5f * sy), CornerRadius(2.5f * sx))
        drawRoundRect(Color(0xFF8397BE).copy(alpha = 0.65f), Offset(22f * sx, 58f * sy), Size(50f * sx, 4f * sy), CornerRadius(2f * sx))
        drawRoundRect(Color(0xFF8397BE).copy(alpha = 0.45f), Offset(22f * sx, 67f * sy), Size(56f * sx, 4f * sy), CornerRadius(2f * sx))

        // Crimson arrow
        val arrowPath = Path().apply {
            moveTo(114f * sx, 52f * sy)
            lineTo(134f * sx, 52f * sy)
            moveTo(134f * sx, 52f * sy)
            lineTo(129f * sx, 47.5f * sy)
            moveTo(134f * sx, 52f * sy)
            lineTo(129f * sx, 56.5f * sy)
        }
        drawPath(arrowPath, Color(0xFFC50337), style = Stroke(1.8f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Right LIVE Analytics card
        drawRoundRect(Color(0xFF021C4F), Offset(146f * sx, 12f * sy), Size(142f * sx, 80f * sy), CornerRadius(14f * sx))
        drawRoundRect(Color(0xFFF4F6FB).copy(alpha = 0.22f), Offset(146f * sx, 12f * sy), Size(142f * sx, 80f * sy), CornerRadius(14f * sx), style = Stroke(1.2f * sx))
        drawRoundRect(Color(0xFFF4F6FB).copy(alpha = 0.88f), Offset(158f * sx, 23f * sy), Size(54f * sx, 5f * sy), CornerRadius(2.5f * sx))
        drawRoundRect(Color(0xFFC50337), Offset(242f * sx, 21f * sy), Size(34f * sx, 11f * sy), CornerRadius(5.5f * sx))
        val liveLayout = textMeasurer.measure(
            text = "LIVE",
            style = TextStyle(color = Color.White, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily)
        )
        drawText(liveLayout, topLeft = Offset(242f * sx + (34f * sx - liveLayout.size.width) / 2f, 21f * sy + (11f * sy - liveLayout.size.height) / 2f))

        // Analytics bars
        drawRoundRect(Color(0xFF1D3E80), Offset(164f * sx, 56f * sy), Size(14f * sx, 24f * sy), CornerRadius(4f * sx))
        drawRoundRect(Color(0xFF2A519E), Offset(184f * sx, 46f * sy), Size(14f * sx, 34f * sy), CornerRadius(4f * sx))
        drawRoundRect(Color(0xFFC50337), Offset(204f * sx, 38f * sy), Size(14f * sx, 42f * sy), CornerRadius(4f * sx))
        drawRoundRect(Color(0xFF2A519E), Offset(224f * sx, 48f * sy), Size(14f * sx, 32f * sy), CornerRadius(4f * sx))
        drawRoundRect(Color(0xFF1D3E80), Offset(244f * sx, 58f * sy), Size(14f * sx, 22f * sy), CornerRadius(4f * sx))

        // Trend overlay line
        val trendPath = Path().apply {
            moveTo(168f * sx, 48f * sy)
            lineTo(191f * sx, 40f * sy)
            lineTo(211f * sx, 33f * sy)
            lineTo(231f * sx, 41f * sy)
            lineTo(251f * sx, 50f * sy)
        }
        drawPath(trendPath, Color(0xFFF4F6FB).copy(alpha = 0.7f), style = Stroke(1.5f * sx, cap = StrokeCap.Round))
    }
}
