package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

sealed interface ExtractedLectureSource {
    data class PdfDocument(
        val fileName: String,
        val bytes: ByteArray
    ) : ExtractedLectureSource

    data class ExtractedPresentationText(
        val fileName: String,
        val slideText: String
    ) : ExtractedLectureSource
}

object QuizFileExtractor {
    private const val MAX_INLINE_FILE_BYTES = 19 * 1024 * 1024 // < 20 MB Firebase AI limit
    private val SLIDE_REGEX = Regex("^ppt/slides/slide(\\d+)\\.xml$", RegexOption.IGNORE_CASE)
    private val NOTES_REGEX = Regex("^ppt/notesSlides/notesSlide(\\d+)\\.xml$", RegexOption.IGNORE_CASE)
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val LEGACY_TEXT_REGEX = Regex("[A-Za-z0-9][A-Za-z0-9 ,.;:()\\-–—'\"?!%+/]{12,}")
    private val LEGACY_NOISE_REGEX = Regex("Microsoft|PowerPoint|Arial|Calibri|Times New Roman|Slide Master|Click to edit", RegexOption.IGNORE_CASE)

    fun readFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "lecture_file"
    }

    fun extractFromUri(context: Context, uri: Uri): ExtractedLectureSource {
        val fileName = readFileName(context, uri)
        val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
        val ext = fileName.substringAfterLast('.', "").lowercase()

        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes()
        } ?: throw IllegalStateException("Could not read the selected file.")

        if (bytes.size > MAX_INLINE_FILE_BYTES) {
            throw IllegalArgumentException("File is too large. Please select a PDF or PPT/PPTX under 19 MB.")
        }

        val isPdf = ext == "pdf" || mimeType == "application/pdf"
        val isPptx = ext == "pptx" || mimeType.contains("presentationml")
        val isPpt = ext == "ppt" || mimeType == "application/vnd.ms-powerpoint"

        return when {
            isPdf -> ExtractedLectureSource.PdfDocument(fileName = fileName, bytes = bytes)
            isPptx -> {
                val text = extractPptxText(bytes)
                if (text.length < 30) {
                    throw IllegalArgumentException(
                        "This PPTX appears to contain mostly images with very little selectable text. Please export it as a PDF or paste lecture notes instead."
                    )
                }
                ExtractedLectureSource.ExtractedPresentationText(fileName = fileName, slideText = text)
            }
            isPpt -> {
                val text = extractLegacyPptText(bytes)
                if (text.length < 50) {
                    throw IllegalArgumentException(
                        "Legacy binary .ppt text could not be reliably extracted. Please save the deck as .pptx or .pdf (or paste the notes) and try again."
                    )
                }
                ExtractedLectureSource.ExtractedPresentationText(fileName = fileName, slideText = text)
            }
            else -> throw IllegalArgumentException("Unsupported file format. Please upload a .pdf, .ppt, or .pptx file.")
        }
    }

    private fun extractPptxText(zipBytes: ByteArray): String {
        val slideXmlMap = mutableMapOf<Int, ByteArray>()
        val notesXmlMap = mutableMapOf<Int, ByteArray>()

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val slideMatch = SLIDE_REGEX.matchEntire(entry.name)
                    if (slideMatch != null) {
                        val slideNum = slideMatch.groupValues[1].toIntOrNull()
                        if (slideNum != null) slideXmlMap[slideNum] = zis.readBytes()
                    } else {
                        val notesMatch = NOTES_REGEX.matchEntire(entry.name)
                        if (notesMatch != null) {
                            val notesNum = notesMatch.groupValues[1].toIntOrNull()
                            if (notesNum != null) notesXmlMap[notesNum] = zis.readBytes()
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (slideXmlMap.isEmpty()) {
            throw IllegalArgumentException(
                "No slides were found inside this PPTX file. Please verify the file is a valid PowerPoint presentation."
            )
        }

        val sortedSlides = slideXmlMap.keys.sorted()
        val sections = sortedSlides.mapIndexedNotNull { index, slideKey ->
            val slideNumber = index + 1
            val slideXml = slideXmlMap[slideKey] ?: return@mapIndexedNotNull null
            val body = extractTextRunsFromXml(slideXml).replace(WHITESPACE_REGEX, " ").trim()
            val notesXml = notesXmlMap[slideKey]
            val notes = if (notesXml != null) {
                extractTextRunsFromXml(notesXml).replace(WHITESPACE_REGEX, " ").trim()
            } else {
                ""
            }
            if (body.isBlank() && notes.isBlank()) {
                null
            } else {
                buildString {
                    append("--- Slide ").append(slideNumber).append(" ---\n")
                    append(body)
                    if (notes.isNotBlank()) {
                        append("\nSpeaker Notes: ").append(notes)
                    }
                }
            }
        }

        return sections.joinToString("\n\n").take(60_000)
    }

    private fun extractTextRunsFromXml(xmlBytes: ByteArray): String {
        val runs = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(InputStreamReader(ByteArrayInputStream(xmlBytes), StandardCharsets.UTF_8))
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                val tagName = parser.name
                if (tagName == "a:t" || tagName == "t") {
                    val text = runCatching { parser.nextText() }.getOrNull()?.trim().orEmpty()
                    if (text.isNotEmpty()) runs.add(text)
                }
            }
            eventType = parser.next()
        }
        return runs.joinToString(" ")
    }

    private fun extractLegacyPptText(bytes: ByteArray): String {
        val utf16Text = String(bytes, StandardCharsets.UTF_16LE)
        val utf16Matches = LEGACY_TEXT_REGEX.findAll(utf16Text).map { it.value }.toList()

        val latinText = String(bytes, StandardCharsets.ISO_8859_1)
        val asciiMatches = LEGACY_TEXT_REGEX.findAll(latinText)
            .map { it.value }
            .filter { it.length >= 18 }
            .toList()

        return (utf16Matches + asciiMatches)
            .distinct()
            .filterNot { LEGACY_NOISE_REGEX.containsMatchIn(it) }
            .joinToString("\n")
            .take(50_000)
            .trim()
    }
}
