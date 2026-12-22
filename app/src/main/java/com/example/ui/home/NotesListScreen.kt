package com.example.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.io.NoteFileHelper
import com.example.data.model.Note
import com.example.data.model.NotesViewMode
import com.example.data.model.SortOrder
import kotlinx.coroutines.launch

@Composable
fun NotesListScreen(
    viewModel: NotesListViewModel,
    onCreateNote: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var showSortMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val result = NoteFileHelper.readNoteFromUri(context, uri)
                result.fold(
                    onSuccess = { imported ->
                        viewModel.importTextNote(
                            title = imported.title,
                            content = imported.content
                        )
                        snackbarHostState.showSnackbar(
                            message = context.getString(
                                R.string.snackbar_import_success,
                                imported.title
                            )
                        )
                    },
                    onFailure = {
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.snackbar_import_failed)
                        )
                    }
                )
            }
        }
    }

    val handleDelete: (Note) -> Unit = { note ->
        viewModel.deleteNote(note)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.snackbar_note_deleted),
                actionLabel = context.getString(R.string.action_undo),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNote,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("create_note_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_create_note)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New note",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isExpanded = maxWidth >= 840.dp
            val isMedium = maxWidth >= 600.dp
            val gridColumns = when {
                isExpanded -> 4
                isMedium -> 3
                else -> 2
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (uiState.viewMode == NotesViewMode.LIST) 820.dp else 1200.dp)
            ) {
                HomeHeaderBar(
                    noteCount = uiState.totalNoteCount,
                    viewMode = uiState.viewMode,
                    sortOrder = uiState.sortOrder,
                    showSortMenu = showSortMenu,
                    showMoreMenu = showMoreMenu,
                    onToggleViewMode = viewModel::toggleViewMode,
                    onSortMenuExpandedChange = { showSortMenu = it },
                    onMoreMenuExpandedChange = { showMoreMenu = it },
                    onSelectSortOrder = { order ->
                        showSortMenu = false
                        viewModel.setSortOrder(order)
                    },
                    onImportTxt = {
                        showMoreMenu = false
                        importLauncher.launch(arrayOf("text/plain", "text/*"))
                    },
                    onOpenSettings = {
                        showMoreMenu = false
                        onOpenSettings()
                    }
                )

                NotesSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChange,
                    onClear = viewModel::clearSearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                when {
                    uiState.isLoading -> {
                        Box(modifier = Modifier.fillMaxSize())
                    }

                    uiState.totalNoteCount == 0 -> {
                        EmptyNotesPlaceholder(
                            onImportTxt = {
                                importLauncher.launch(arrayOf("text/plain", "text/*"))
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                        )
                    }

                    !uiState.hasResults -> {
                        EmptySearchPlaceholder(
                            onClearSearch = viewModel::clearSearch,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                        )
                    }

                    uiState.viewMode == NotesViewMode.LIST -> {
                        NotesListContent(
                            pinnedNotes = uiState.pinnedNotes,
                            otherNotes = uiState.otherNotes,
                            onOpenNote = onOpenNote,
                            onDeleteNote = handleDelete
                        )
                    }

                    else -> {
                        NotesGridContent(
                            pinnedNotes = uiState.pinnedNotes,
                            otherNotes = uiState.otherNotes,
                            columns = gridColumns,
                            onOpenNote = onOpenNote,
                            onDeleteNote = handleDelete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderBar(
    noteCount: Int,
    viewMode: NotesViewMode,
    sortOrder: SortOrder,
    showSortMenu: Boolean,
    showMoreMenu: Boolean,
    onToggleViewMode: () -> Unit,
    onSortMenuExpandedChange: (Boolean) -> Unit,
    onMoreMenuExpandedChange: (Boolean) -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
    onImportTxt: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (noteCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = noteCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleViewMode,
                modifier = Modifier.testTag("toggle_view_mode_button")
            ) {
                Icon(
                    imageVector = if (viewMode == NotesViewMode.LIST) {
                        Icons.Rounded.GridView
                    } else {
                        Icons.AutoMirrored.Rounded.ViewList
                    },
                    contentDescription = stringResource(
                        if (viewMode == NotesViewMode.LIST) {
                            R.string.cd_toggle_view_grid
                        } else {
                            R.string.cd_toggle_view_list
                        }
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(
                    onClick = { onSortMenuExpandedChange(true) },
                    modifier = Modifier.testTag("sort_notes_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = stringResource(R.string.cd_sort_notes),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { onSortMenuExpandedChange(false) }
                ) {
                    Text(
                        text = stringResource(R.string.sort_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SortOptionItem(
                        label = stringResource(R.string.sort_modified_newest),
                        selected = sortOrder == SortOrder.MODIFIED_DESC,
                        onClick = { onSelectSortOrder(SortOrder.MODIFIED_DESC) },
                        testTag = "sort_modified_desc"
                    )
                    SortOptionItem(
                        label = stringResource(R.string.sort_modified_oldest),
                        selected = sortOrder == SortOrder.MODIFIED_ASC,
                        onClick = { onSelectSortOrder(SortOrder.MODIFIED_ASC) },
                        testTag = "sort_modified_asc"
                    )
                    SortOptionItem(
                        label = stringResource(R.string.sort_created_newest),
                        selected = sortOrder == SortOrder.CREATED_DESC,
                        onClick = { onSelectSortOrder(SortOrder.CREATED_DESC) },
                        testTag = "sort_created_desc"
                    )
                    SortOptionItem(
                        label = stringResource(R.string.sort_created_oldest),
                        selected = sortOrder == SortOrder.CREATED_ASC,
                        onClick = { onSelectSortOrder(SortOrder.CREATED_ASC) },
                        testTag = "sort_created_asc"
                    )
                    SortOptionItem(
                        label = stringResource(R.string.sort_title_az),
                        selected = sortOrder == SortOrder.TITLE_ASC,
                        onClick = { onSelectSortOrder(SortOrder.TITLE_ASC) },
                        testTag = "sort_title_asc"
                    )
                    SortOptionItem(
                        label = stringResource(R.string.sort_title_za),
                        selected = sortOrder == SortOrder.TITLE_DESC,
                        onClick = { onSelectSortOrder(SortOrder.TITLE_DESC) },
                        testTag = "sort_title_desc"
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { onMoreMenuExpandedChange(true) },
                    modifier = Modifier.testTag("home_more_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { onMoreMenuExpandedChange(false) }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_import_txt)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FileOpen,
                                contentDescription = null
                            )
                        },
                        onClick = onImportTxt,
                        modifier = Modifier.testTag("menu_import_txt")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_settings)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null
                            )
                        },
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("menu_settings")
                    )
                }
            }
        }
    }
}

@Composable
private fun SortOptionItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        },
        trailingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun NotesSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_notes_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_notes_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(10.dp))
            }
        }
    }
}

@Composable
private fun NotesListContent(
    pinnedNotes: List<Note>,
    otherNotes: List<Note>,
    onOpenNote: (Long) -> Unit,
    onDeleteNote: (Note) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notes_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (pinnedNotes.isNotEmpty()) {
            item(key = "header_pinned") {
                SectionLabel(text = stringResource(R.string.section_pinned))
            }
            items(items = pinnedNotes, key = { it.id }) { note ->
                SwipeableNoteCard(
                    note = note,
                    isGrid = false,
                    onClick = { onOpenNote(note.id) },
                    onDelete = { onDeleteNote(note) }
                )
            }
        }

        if (otherNotes.isNotEmpty()) {
            if (pinnedNotes.isNotEmpty()) {
                item(key = "header_others") {
                    SectionLabel(
                        text = stringResource(R.string.section_notes),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            items(items = otherNotes, key = { it.id }) { note ->
                SwipeableNoteCard(
                    note = note,
                    isGrid = false,
                    onClick = { onOpenNote(note.id) },
                    onDelete = { onDeleteNote(note) }
                )
            }
        }
    }
}

@Composable
private fun NotesGridContent(
    pinnedNotes: List<Note>,
    otherNotes: List<Note>,
    columns: Int,
    onOpenNote: (Long) -> Unit,
    onDeleteNote: (Note) -> Unit
) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxSize()
            .testTag("notes_grid"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 96.dp
        ),
        verticalItemSpacing = 10.dp,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (pinnedNotes.isNotEmpty()) {
            item(key = "grid_header_pinned", span = StaggeredGridItemSpan.FullLine) {
                SectionLabel(text = stringResource(R.string.section_pinned))
            }
            items(items = pinnedNotes, key = { it.id }) { note ->
                SwipeableNoteCard(
                    note = note,
                    isGrid = true,
                    onClick = { onOpenNote(note.id) },
                    onDelete = { onDeleteNote(note) }
                )
            }
        }

        if (otherNotes.isNotEmpty()) {
            if (pinnedNotes.isNotEmpty()) {
                item(key = "grid_header_others", span = StaggeredGridItemSpan.FullLine) {
                    SectionLabel(
                        text = stringResource(R.string.section_notes),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            items(items = otherNotes, key = { it.id }) { note ->
                SwipeableNoteCard(
                    note = note,
                    isGrid = true,
                    onClick = { onOpenNote(note.id) },
                    onDelete = { onDeleteNote(note) }
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        modifier = modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun EmptyNotesPlaceholder(
    onImportTxt: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(bottom = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_notes_1797904768594),
                contentDescription = stringResource(R.string.cd_empty_notes_illustration),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth(0.7f)
                    .height(175.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.empty_notes_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_notes_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(
            onClick = onImportTxt,
            modifier = Modifier.testTag("empty_state_import_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.FileOpen,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.action_import_txt))
        }
    }
}

@Composable
private fun EmptySearchPlaceholder(
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(bottom = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.empty_search_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.empty_search_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        FilledTonalButton(
            onClick = onClearSearch,
            modifier = Modifier.testTag("empty_search_clear_button")
        ) {
            Text(text = stringResource(R.string.action_clear_search))
        }
    }
}
