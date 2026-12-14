package com.example.ui.teacher

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuizDifficulty
import com.example.model.QuizDraft
import com.example.model.QuizQuestionTypeFilter
import com.example.ui.components.QuizlyButton
import com.example.ui.components.QuizlyButtonVariant
import com.example.ui.components.QuizlyCard
import com.example.ui.components.QuizlySegmentedControl
import com.example.ui.components.QuizlyTextField
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QuizlyTheme
import com.example.util.QuizFileExtractor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SAMPLE_LECTURE_NOTES = """Cellular Respiration & ATP Production — Lecture Summary

1. Glycolysis occurs in the cytoplasm and breaks one 6-carbon glucose molecule into two 3-carbon pyruvate molecules. It produces a net gain of 2 ATP and 2 NADH, and does not require oxygen (anaerobic).
2. Pyruvate Oxidation takes place in the mitochondrial matrix, converting each pyruvate into Acetyl-CoA while releasing CO2 and generating NADH.
3. The Citric Acid Cycle (Krebs Cycle) completes the breakdown of glucose derivatives in the mitochondrial matrix, yielding 2 ATP (or GTP), 6 NADH, 2 FADH2, and 4 CO2 per glucose molecule.
4. Oxidative Phosphorylation occurs across the inner mitochondrial membrane. Electrons from NADH and FADH2 travel through the electron transport chain to oxygen (the final electron acceptor, forming water), pumping protons into the intermembrane space to establish a proton-motive force.
5. Chemiosmosis uses ATP synthase to harness proton flow back into the matrix, synthesizing roughly 26 to 28 ATP per glucose molecule—making oxidative phosphorylation responsible for the vast majority of cellular ATP."""

private enum class SourceInputMode { FILE, NOTES }

private data class ProgressStageInfo(val label: String, val pct: Int)

private val PROGRESS_STAGES = listOf(
    ProgressStageInfo("Reading lecture material...", 30),
    ProgressStageInfo("Drafting questions...", 66),
    ProgressStageInfo("Adding AI explanations...", 92)
)

private val ACCEPTED_DOCUMENT_MIME_TYPES = arrayOf(
    "application/pdf",
    "application/vnd.ms-powerpoint",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation"
)

@Composable
fun QuizGeneratorScreen(
    onGenerateDraft: suspend (
        fileUri: Uri?,
        notesText: String,
        questionCount: Int,
        difficulty: QuizDifficulty,
        questionType: QuizQuestionTypeFilter
    ) -> Result<QuizDraft>,
    onGenerated: (QuizDraft) -> Unit
) {
    val palette = QuizlyTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceMode by rememberSaveable { mutableStateOf(SourceInputMode.FILE) }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedFileSizeBytes by remember { mutableStateOf<Long?>(null) }

    var notesText by rememberSaveable { mutableStateOf("") }
    var questionCount by rememberSaveable { mutableIntStateOf(10) }
    var difficulty by rememberSaveable { mutableStateOf(QuizDifficulty.MEDIUM) }
    var questionType by rememberSaveable { mutableStateOf(QuizQuestionTypeFilter.MCQ) }

    var generating by remember { mutableStateOf(false) }
    var progressStage by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(generating) {
        if (!generating) {
            progressStage = 0
            return@LaunchedEffect
        }
        delay(650)
        progressStage = 1
        delay(1200)
        progressStage = 2
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        errorMessage = null

        val name = QuizFileExtractor.readFileName(context, uri)
        val ext = name.substringAfterLast('.', "").lowercase()
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val validExt = ext == "pdf" || ext == "ppt" || ext == "pptx" ||
            mime == "application/pdf" ||
            mime.contains("powerpoint") ||
            mime.contains("presentationml")

        if (!validExt) {
            errorMessage = "Select a .pdf, .ppt, or .pptx file."
            return@rememberLauncherForActivityResult
        }

        val sizeBytes = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
            } else null
        }

        if (sizeBytes != null && sizeBytes > 19L * 1024L * 1024L) {
            errorMessage = "File exceeds 19 MB limit."
            return@rememberLauncherForActivityResult
        }

        selectedFileUri = uri
        selectedFileName = name
        selectedFileSizeBytes = sizeBytes
    }

    val activeStage = PROGRESS_STAGES.getOrElse(progressStage) { PROGRESS_STAGES[0] }
    val animatedStagePct by animateFloatAsState(
        targetValue = activeStage.pct / 100f,
        label = "GeneratorProgress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Source Card
        QuizlyCard(cornerRadius = 22.dp) {
            QuizlySegmentedControl(
                options = listOf(
                    SourceInputMode.FILE to "PDF / PPT",
                    SourceInputMode.NOTES to "Paste Notes"
                ),
                selected = sourceMode,
                onSelect = {
                    sourceMode = it
                    errorMessage = null
                },
                icons = mapOf(
                    SourceInputMode.FILE to Icons.Filled.UploadFile,
                    SourceInputMode.NOTES to Icons.Filled.Description
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (sourceMode == SourceInputMode.FILE) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.bgSecondary)
                        .clickable(enabled = !generating) {
                            documentPickerLauncher.launch(ACCEPTED_DOCUMENT_MIME_TYPES)
                        }
                        .testTag("generator_pick_file_box")
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            color = palette.borderStrong,
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (selectedFileUri != null) "Replace document" else "Tap to select lecture slides",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = palette.text
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ".pdf, .ppt, .pptx · 19 MB max",
                            fontSize = 12.sp,
                            color = palette.textMuted
                        )
                    }
                }

                if (selectedFileName != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accentBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedFileName.orEmpty(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                selectedFileSizeBytes?.let { bytes ->
                                    Text(
                                        text = formatReadableSize(bytes),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                selectedFileUri = null
                                selectedFileName = null
                                selectedFileSizeBytes = null
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove file",
                                tint = palette.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lecture Notes",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary
                    )
                    QuizlyButton(
                        onClick = {
                            notesText = SAMPLE_LECTURE_NOTES
                            errorMessage = null
                        },
                        variant = QuizlyButtonVariant.SECONDARY,
                        minHeight = 36.dp,
                        horizontalPadding = 12.dp,
                        tag = "generator_fill_sample_btn"
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text("Sample", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                QuizlyTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    placeholder = "Paste notes or key points...",
                    singleLine = false,
                    minLines = 6,
                    maxLines = 10,
                    cornerRadius = 16.dp,
                    modifier = Modifier.testTag("generator_notes_input")
                )
            }
        }

        // Settings Card
        QuizlyCard(cornerRadius = 22.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Questions",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { questionCount = (questionCount - 1).coerceAtLeast(5) },
                        enabled = !generating && questionCount > 5,
                        shape = CircleShape,
                        color = palette.bgSecondary,
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier.size(38.dp).testTag("generator_dec_count")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Decrease question count",
                                tint = palette.text,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = questionCount.toString(),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = palette.text,
                        modifier = Modifier.width(32.dp),
                        maxLines = 1
                    )
                    Surface(
                        onClick = { questionCount = (questionCount + 1).coerceAtMost(30) },
                        enabled = !generating && questionCount < 30,
                        shape = CircleShape,
                        color = palette.bgSecondary,
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier.size(38.dp).testTag("generator_inc_count")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Increase question count",
                                tint = palette.text,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Slider(
                value = questionCount.toFloat(),
                onValueChange = { questionCount = it.toInt().coerceIn(5, 30) },
                valueRange = 5f..30f,
                enabled = !generating,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.track
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            QuizlySegmentedControl(
                options = listOf(
                    QuizDifficulty.EASY to "Easy",
                    QuizDifficulty.MEDIUM to "Medium",
                    QuizDifficulty.HARD to "Hard"
                ),
                selected = difficulty,
                onSelect = { if (!generating) difficulty = it }
            )

            Spacer(modifier = Modifier.height(14.dp))

            val typeOptions = listOf(
                QuizQuestionTypeFilter.MCQ to "MCQ",
                QuizQuestionTypeFilter.TRUE_FALSE to "True/False",
                QuizQuestionTypeFilter.SHORT_ANSWER to "Short",
                QuizQuestionTypeFilter.MIXED to "Mixed"
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                typeOptions.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (filter, label) ->
                            val selected = questionType == filter
                            QuizlyButton(
                                onClick = { if (!generating) questionType = filter },
                                variant = if (selected) QuizlyButtonVariant.PRIMARY else QuizlyButtonVariant.SECONDARY,
                                minHeight = 40.dp,
                                modifier = Modifier.weight(1f),
                                tag = "generator_type_${filter.wireValue}"
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        if (generating) {
            QuizlyCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                        Text(
                            text = activeStage.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.text
                        )
                    }
                    Text(
                        text = "${activeStage.pct}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.track)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedStagePct)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.dangerSoft)
                    .border(1.dp, palette.danger.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.danger
                )
            }
        }

        QuizlyButton(
            onClick = {
                errorMessage = null
                val cleanNotes = notesText.trim()
                if (sourceMode == SourceInputMode.FILE && selectedFileUri == null && cleanNotes.length < 30) {
                    errorMessage = "Upload a PDF or PowerPoint file first."
                    return@QuizlyButton
                }
                if (sourceMode == SourceInputMode.NOTES && cleanNotes.length < 30) {
                    errorMessage = "Paste at least 30 characters of notes."
                    return@QuizlyButton
                }
                generating = true
                scope.launch {
                    val result = onGenerateDraft(
                        if (sourceMode == SourceInputMode.FILE) selectedFileUri else null,
                        cleanNotes,
                        questionCount,
                        difficulty,
                        questionType
                    )
                    generating = false
                    result.fold(
                        onSuccess = onGenerated,
                        onFailure = { err ->
                            errorMessage = err.localizedMessage ?: "Failed to generate quiz."
                        }
                    )
                }
            },
            variant = QuizlyButtonVariant.PRIMARY,
            loading = generating,
            modifier = Modifier.fillMaxWidth(),
            tag = "generator_submit_btn"
        ) {
            if (!generating) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (generating) "Creating $questionCount Questions..." else "Generate $questionCount Questions",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun formatReadableSize(bytes: Long): String {
    if (bytes < 1024L * 1024L) {
        return "${(bytes / 1024L).coerceAtLeast(1)} KB"
    }
    return String.format("%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
}
