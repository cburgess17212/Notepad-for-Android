package com.example.ui.editor

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.io.NoteFileHelper
import com.example.data.model.EditorFontFamily
import com.example.data.model.NoteTagPreset
import com.example.ui.theme.EditorialMonoFamily
import com.example.ui.theme.EditorialSansFamily
import com.example.ui.theme.EditorialSerifFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var showTagPicker by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val handleNavigateBack: () -> Unit = {
        coroutineScope.launch {
            viewModel.flushSaveBeforeNavigateBack()
            onNavigateBack()
        }
    }

    BackHandler(onBack = handleNavigateBack)

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.flushSaveAsync()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val state = viewModel.uiState.value
                val result = NoteFileHelper.writeNoteToUri(
                    context = context,
                    uri = uri,
                    title = state.title,
                    content = state.content,
                    modifiedAt = state.modifiedAt
                )
                result.fold(
                    onSuccess = { filename ->
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.snackbar_export_success, filename)
                        )
                    },
                    onFailure = {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.snackbar_export_failed)
                        )
                    }
                )
            }
        }
    }

    val triggerExport: () -> Unit = {
        val suggestedName = NoteFileHelper.buildSuggestedFileName(uiState.title)
        exportLauncher.launch(suggestedName)
    }

    val triggerShare: () -> Unit = {
        NoteFileHelper.shareNote(
            context = context,
            title = uiState.title,
            content = uiState.content
        )
    }

    val triggerDuplicate: () -> Unit = {
        coroutineScope.launch {
            val suffix = context.getString(R.string.copy_suffix)
            val duplicated = viewModel.duplicateCurrentNote(suffix)
            if (duplicated) {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.snackbar_note_duplicated)
                )
            }
        }
    }

    val activeTagColor = remember(uiState.tagColor) {
        uiState.tagColor?.let { Color(it) }
    }

    val bodyFontFamily = when (preferences.editorFontFamily) {
        EditorFontFamily.SANS_SERIF -> EditorialSansFamily
        EditorFontFamily.MONOSPACE -> EditorialMonoFamily
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            )
        },
        topBar = {
            Column {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val showAllIcons = maxWidth >= 600.dp

                    TopAppBar(
                        title = {},
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = handleNavigateBack,
                                modifier = Modifier.testTag("editor_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_navigate_back)
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    val pinned = viewModel.togglePin()
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            context.getString(
                                                if (pinned) R.string.snackbar_note_pinned
                                                else R.string.snackbar_note_unpinned
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("editor_pin_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPinned) {
                                        Icons.Filled.PushPin
                                    } else {
                                        Icons.Outlined.PushPin
                                    },
                                    contentDescription = stringResource(
                                        if (uiState.isPinned) R.string.cd_unpin_note
                                        else R.string.cd_pin_note
                                    ),
                                    tint = if (uiState.isPinned) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.rotate(if (uiState.isPinned) 32f else 0f)
                                )
                            }

                            IconButton(
                                onClick = { showTagPicker = !showTagPicker },
                                modifier = Modifier.testTag("editor_tag_color_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = stringResource(R.string.cd_tag_color),
                                    tint = activeTagColor ?: if (showTagPicker) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            IconButton(
                                onClick = triggerExport,
                                modifier = Modifier.testTag("editor_export_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SaveAlt,
                                    contentDescription = stringResource(R.string.cd_export_note)
                                )
                            }

                            IconButton(
                                onClick = triggerShare,
                                modifier = Modifier.testTag("editor_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.cd_share_note)
                                )
                            }

                            if (showAllIcons) {
                                IconButton(
                                    onClick = triggerDuplicate,
                                    modifier = Modifier.testTag("editor_duplicate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_duplicate_note)
                                    )
                                }
                                IconButton(
                                    onClick = { showDeleteDialog = true },
                                    modifier = Modifier.testTag("editor_delete_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_note),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                Box {
                                    IconButton(
                                        onClick = { showOverflowMenu = true },
                                        modifier = Modifier.testTag("editor_more_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.cd_more_options)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = { showOverflowMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.editor_duplicate)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                triggerDuplicate()
                                            },
                                            modifier = Modifier.testTag("editor_menu_duplicate")
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.editor_export_txt)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.SaveAlt,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                triggerExport()
                                            },
                                            modifier = Modifier.testTag("editor_menu_export")
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.editor_share)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Share,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                triggerShare()
                                            },
                                            modifier = Modifier.testTag("editor_menu_share")
                                        )
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.editor_delete),
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showDeleteDialog = true
                                            },
                                            modifier = Modifier.testTag("editor_menu_delete")
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                if (activeTagColor != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(activeTagColor.copy(alpha = 0.85f))
                    )
                }

                AnimatedVisibility(
                    visible = showTagPicker,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    TagColorPickerBar(
                        selectedColor = uiState.tagColor,
                        onSelectColor = { color ->
                            viewModel.setTagColor(color)
                        }
                    )
                }
            }
        },
        bottomBar = {
            EditorFooterBar(
                wordCount = uiState.wordCount,
                charCount = uiState.charCount,
                isSaving = uiState.isSaving,
                lastSavedAt = uiState.lastSavedAt,
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 22.dp, vertical = 14.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (uiState.title.isEmpty()) {
                        Text(
                            text = stringResource(R.string.editor_title_placeholder),
                            style = TextStyle(
                                fontFamily = EditorialSerifFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = preferences.editorFontSize.titleSp.sp,
                                lineHeight = (preferences.editorFontSize.titleSp + 7f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                    BasicTextField(
                        value = uiState.title,
                        onValueChange = viewModel::onTitleChange,
                        textStyle = TextStyle(
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = preferences.editorFontSize.titleSp.sp,
                            lineHeight = (preferences.editorFontSize.titleSp + 7f).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_title_input")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 360.dp)
                ) {
                    if (uiState.content.isEmpty()) {
                        Text(
                            text = stringResource(R.string.editor_body_placeholder),
                            style = TextStyle(
                                fontFamily = bodyFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = preferences.editorFontSize.bodySp.sp,
                                lineHeight = preferences.editorFontSize.lineHeightSp.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                    BasicTextField(
                        value = uiState.content,
                        onValueChange = viewModel::onContentChange,
                        textStyle = TextStyle(
                            fontFamily = bodyFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = preferences.editorFontSize.bodySp.sp,
                            lineHeight = preferences.editorFontSize.lineHeightSp.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 360.dp)
                            .testTag("editor_body_input")
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_dialog_title)) },
            text = { Text(stringResource(R.string.delete_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        coroutineScope.launch {
                            viewModel.deleteCurrentNote()
                            onNavigateBack()
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.testTag("cancel_delete_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TagColorPickerBar(
    selectedColor: Long?,
    onSelectColor: (Long?) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val noneDescription = stringResource(R.string.editor_tag_color_none)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(
                        width = if (selectedColor == null) 2.dp else 1.dp,
                        color = if (selectedColor == null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape
                    )
                    .semantics { contentDescription = noneDescription }
                    .clickable(
                        role = Role.RadioButton,
                        onClick = { onSelectColor(null) }
                    )
                    .testTag("tag_color_none"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            NoteTagPreset.entries.forEach { preset ->
                val isSelected = selectedColor == preset.colorArgb
                val label = stringResource(preset.labelRes)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(preset.color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                Color.Black.copy(alpha = 0.12f)
                            },
                            shape = CircleShape
                        )
                        .semantics { contentDescription = label }
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onSelectColor(preset.colorArgb) }
                        )
                        .testTag("tag_color_${preset.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorFooterBar(
    wordCount: Int,
    charCount: Int,
    isSaving: Boolean,
    lastSavedAt: Long?,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    val statusText = when {
        isSaving -> stringResource(R.string.editor_saving)
        lastSavedAt != null -> stringResource(
            R.string.editor_saved_at,
            NoteFileHelper.formatSavedTime(lastSavedAt)
        )
        else -> stringResource(R.string.editor_draft)
    }
    val wordLabel = if (wordCount == 1) "1 word" else "$wordCount words"
    val charLabel = if (charCount == 1) "1 char" else "$charCount chars"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$wordLabel · $charLabel · $statusText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_stats_footer")
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.cd_undo_edit),
                            tint = if (canUndo) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.testTag("editor_redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = stringResource(R.string.cd_redo_edit),
                            tint = if (canRedo) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                    }
                }
            }
        }
    }
}
