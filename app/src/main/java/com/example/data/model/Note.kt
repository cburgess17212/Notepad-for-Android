package com.example.data.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val tagColor: Long? = null,
    val wordCount: Int = 0,
    val charCount: Int = 0
)

object NoteTextMetrics {
    private val whitespaceRegex = Regex("\\s+")

    fun computeWordCount(title: String, content: String): Int {
        val combined = buildString {
            if (title.isNotBlank()) append(title.trim())
            if (content.isNotBlank()) {
                if (isNotEmpty()) append(' ')
                append(content.trim())
            }
        }
        if (combined.isBlank()) return 0
        return combined.split(whitespaceRegex).count { it.isNotEmpty() }
    }

    fun computeCharCount(title: String, content: String): Int {
        return title.length + content.length
    }

    fun computeBodyWordCount(content: String): Int {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(whitespaceRegex).count { it.isNotEmpty() }
    }
}

enum class NoteTagPreset(
    val colorArgb: Long,
    @param:StringRes val labelRes: Int
) {
    TERRACOTTA(0xFFD05A34L, R.string.tag_terracotta),
    AMBER(0xFFC98A1EL, R.string.tag_amber),
    SAGE(0xFF4D805CL, R.string.tag_sage),
    SLATE(0xFF3E6C94L, R.string.tag_slate),
    PLUM(0xFF83547BL, R.string.tag_plum),
    ROSE(0xFFC04E64L, R.string.tag_rose);

    val color: Color
        get() = Color(colorArgb)

    companion object {
        fun fromArgb(argb: Long?): NoteTagPreset? =
            entries.firstOrNull { it.colorArgb == argb }
    }
}
