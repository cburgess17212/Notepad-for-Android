package com.example.data.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class EditorFontSize(val bodySp: Float, val titleSp: Float, val lineHeightSp: Float) {
    SMALL(bodySp = 14f, titleSp = 22f, lineHeightSp = 22f),
    MEDIUM(bodySp = 16.5f, titleSp = 25f, lineHeightSp = 26f),
    LARGE(bodySp = 19.5f, titleSp = 29f, lineHeightSp = 31f)
}

enum class EditorFontFamily {
    SANS_SERIF,
    MONOSPACE
}

enum class NotesViewMode {
    LIST,
    GRID
}

enum class SortOrder {
    MODIFIED_DESC,
    MODIFIED_ASC,
    CREATED_DESC,
    CREATED_ASC,
    TITLE_ASC,
    TITLE_DESC
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val editorFontSize: EditorFontSize = EditorFontSize.MEDIUM,
    val editorFontFamily: EditorFontFamily = EditorFontFamily.SANS_SERIF,
    val viewMode: NotesViewMode = NotesViewMode.LIST,
    val sortOrder: SortOrder = SortOrder.MODIFIED_DESC
)
