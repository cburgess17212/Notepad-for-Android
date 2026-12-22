package com.example.data.io

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ImportedNoteContent(
    val title: String,
    val content: String,
    val displayName: String
)

object NoteFileHelper {

    fun buildSuggestedFileName(title: String): String {
        val cleaned = title
            .trim()
            .replace(Regex("[^\\p{L}\\p{N}\\s_-]"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_')
            .take(64)
        val base = cleaned.ifEmpty { "Untitled_Note" }
        return if (base.endsWith(".txt", ignoreCase = true)) base else "$base.txt"
    }

    fun formatNoteForExport(title: String, content: String, modifiedAt: Long): String {
        val resolvedTitle = title.trim().ifEmpty { "Untitled Note" }
        val formattedDate = DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM,
            DateFormat.SHORT,
            Locale.getDefault()
        ).format(Date(modifiedAt))

        return buildString {
            appendLine(resolvedTitle)
            appendLine("Last modified: $formattedDate")
            appendLine("----------------------------------------")
            appendLine()
            append(content)
            if (content.isNotEmpty() && !content.endsWith("\n")) {
                appendLine()
            }
        }
    }

    suspend fun writeNoteToUri(
        context: Context,
        uri: Uri,
        title: String,
        content: String,
        modifiedAt: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = formatNoteForExport(title, content, modifiedAt)
            val outputStream = context.contentResolver.openOutputStream(uri, "wt")
                ?: context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open output stream")
            outputStream.use { stream ->
                OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                    writer.write(payload)
                    writer.flush()
                }
            }
            queryDisplayName(context, uri) ?: buildSuggestedFileName(title)
        }
    }

    suspend fun readNoteFromUri(
        context: Context,
        uri: Uri
    ): Result<ImportedNoteContent> = withContext(Dispatchers.IO) {
        runCatching {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open input stream")
            val rawText = inputStream.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.removePrefix("\uFEFF") // Strip optional UTF-8 BOM

            val displayName = queryDisplayName(context, uri) ?: "Imported_Note.txt"
            val titleFromFile = displayName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .trim()
                .ifEmpty { "Imported Note" }

            ImportedNoteContent(
                title = titleFromFile,
                content = rawText.replace("\r\n", "\n"),
                displayName = displayName
            )
        }
    }

    fun shareNote(context: Context, title: String, content: String) {
        val shareText = buildString {
            if (title.isNotBlank()) {
                append(title.trim())
                if (content.isNotBlank()) {
                    append("\n\n")
                }
            }
            append(content)
        }.ifBlank { context.getString(R.string.untitled_note) }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            if (title.isNotBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, title.trim())
            }
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(
            sendIntent,
            context.getString(R.string.share_chooser_title)
        )
        context.startActivity(chooser)
    }

    fun formatCardTimestamp(timestamp: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestamp }
        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
        val sameDay = sameYear && now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val isYesterday = yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)

        return when {
            sameDay -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
            isYesterday -> "Yesterday"
            sameYear -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatSavedTime(timestamp: Long): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
