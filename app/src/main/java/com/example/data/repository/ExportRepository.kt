package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.audio.AudioStorageManager
import com.example.core.common.TimeFormatters
import com.example.domain.models.KeyPointItem
import com.example.domain.models.VaultNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Exports original audio, plain-text transcript, Markdown summary, or PDF summary via Share Sheet (spec V9).
 * Nothing is uploaded automatically.
 */
class ExportRepository(
    private val context: Context,
    private val storageManager: AudioStorageManager,
) {
    private val authority: String
        get() = "${context.packageName}.fileprovider"

    fun shareOriginalAudio(note: VaultNote): Intent? {
        val file = File(note.audioPath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(context, authority, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/aac"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, note.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun createTranscriptTextShareIntent(note: VaultNote): Intent = withContext(Dispatchers.IO) {
        val safeName = sanitizeFilename(note.title)
        val outFile = File(storageManager.exportsDir, "$safeName-transcript.txt")
        val content = buildString {
            appendLine(note.title)
            appendLine(TimeFormatters.formatDateTime(note.createdAtMs))
            appendLine("Duration: ${TimeFormatters.formatDurationMs(note.durationMs)}")
            appendLine()
            if (note.activeSegments.isEmpty()) {
                appendLine("No transcript available yet.")
            } else {
                note.activeSegments.forEach { seg ->
                    appendLine("[${TimeFormatters.formatDurationMs(seg.startMs)}] ${seg.text}")
                }
            }
        }
        outFile.writeText(content)
        val uri = FileProvider.getUriForFile(context, authority, outFile)
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${note.title} — Transcript")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun createMarkdownShareIntent(note: VaultNote, keyPoints: List<KeyPointItem>): Intent =
        withContext(Dispatchers.IO) {
            val safeName = sanitizeFilename(note.title)
            val outFile = File(storageManager.exportsDir, "$safeName-summary.md")
            val content = buildString {
                appendLine("# ${note.title}")
                appendLine()
                appendLine("- **Recorded:** ${TimeFormatters.formatDateTime(note.createdAtMs)}")
                appendLine("- **Duration:** ${TimeFormatters.formatDurationMs(note.durationMs)}")
                if (note.tags.isNotEmpty()) {
                    appendLine("- **Tags:** ${note.tags.joinToString(", ") { "#$it" }}")
                }
                appendLine()
                if (note.tldr.isNotBlank()) {
                    appendLine("## TL;DR")
                    appendLine(note.tldr)
                    appendLine()
                }
                if (keyPoints.isNotEmpty()) {
                    appendLine("## Key Points")
                    keyPoints.forEach { kp ->
                        appendLine("- **[${TimeFormatters.formatDurationMs(kp.timestampMs)}]** ${kp.text}")
                    }
                    appendLine()
                }
                if (note.decisions.isNotEmpty()) {
                    appendLine("## Decisions & Ideas")
                    note.decisions.forEach { appendLine("- $it") }
                    appendLine()
                }
                if (note.openQuestions.isNotEmpty()) {
                    appendLine("## Open Questions")
                    note.openQuestions.forEach { appendLine("- $it") }
                    appendLine()
                }
            }
            outFile.writeText(content)
            val uri = FileProvider.getUriForFile(context, authority, outFile)
            Intent(Intent.ACTION_SEND).apply {
                type = "text/markdown"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${note.title} — Summary")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

    suspend fun createPdfShareIntent(note: VaultNote, keyPoints: List<KeyPointItem>): Intent =
        withContext(Dispatchers.IO) {
            val safeName = sanitizeFilename(note.title)
            val outFile = File(storageManager.exportsDir, "$safeName-summary.pdf")
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val metaPaint = Paint().apply {
                color = Color.parseColor("#475569")
                textSize = 11f
                isAntiAlias = true
            }
            val headingPaint = Paint().apply {
                color = Color.parseColor("#2563EB")
                textSize = 13f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#1E293B")
                textSize = 11f
                isAntiAlias = true
            }

            var y = 56f
            canvas.drawText(note.title.take(52), 40f, y, titlePaint)
            y += 22f
            canvas.drawText(
                "${TimeFormatters.formatDateTime(note.createdAtMs)} · ${TimeFormatters.formatDurationMs(note.durationMs)}",
                40f,
                y,
                metaPaint,
            )
            y += 28f

            fun drawWrappedSection(heading: String, lines: List<String>) {
                if (lines.isEmpty() || y > 780f) return
                canvas.drawText(heading, 40f, y, headingPaint)
                y += 18f
                lines.forEach { rawLine ->
                    wrapText(rawLine, 82).forEach { wrapped ->
                        if (y < 800f) {
                            canvas.drawText(wrapped, 40f, y, bodyPaint)
                            y += 15f
                        }
                    }
                    y += 4f
                }
                y += 12f
            }

            if (note.tldr.isNotBlank()) {
                drawWrappedSection("TL;DR", listOf(note.tldr))
            }
            drawWrappedSection(
                "KEY POINTS",
                keyPoints.map { "[${TimeFormatters.formatDurationMs(it.timestampMs)}] ${it.text}" }
            )
            drawWrappedSection("DECISIONS & IDEAS", note.decisions.map { "• $it" })
            drawWrappedSection("OPEN QUESTIONS", note.openQuestions.map { "• $it" })

            doc.finishPage(page)
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, authority, outFile)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${note.title} — Summary PDF")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            if (current.length + word.length + 1 > maxChars && current.isNotEmpty()) {
                lines.add(current.toString())
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(word)
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun sanitizeFilename(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(40).ifBlank { "max-note" }
}
