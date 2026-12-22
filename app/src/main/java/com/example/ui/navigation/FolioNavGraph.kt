package com.example.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppContainer
import com.example.ui.editor.NoteEditorScreen
import com.example.ui.editor.NoteEditorViewModel
import com.example.ui.home.NotesListScreen
import com.example.ui.home.NotesListViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel

object FolioRoutes {
    const val HOME = "notes_list"
    const val EDITOR_ARG_ID = "noteId"
    const val EDITOR_PATTERN = "note_editor/{$EDITOR_ARG_ID}"
    const val SETTINGS = "settings"

    fun editor(noteId: Long = -1L): String = "note_editor/$noteId"
}

@Composable
fun FolioNavGraph(
    appContainer: AppContainer,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = FolioRoutes.HOME,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) + slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(240),
                initialOffset = { it / 10 }
            )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(200))
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(200)) + slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(220),
                targetOffset = { it / 10 }
            )
        }
    ) {
        composable(route = FolioRoutes.HOME) {
            val viewModel: NotesListViewModel = viewModel(
                factory = NotesListViewModel.Factory(
                    noteRepository = appContainer.noteRepository,
                    settingsRepository = appContainer.settingsRepository
                )
            )
            NotesListScreen(
                viewModel = viewModel,
                onCreateNote = {
                    navController.navigate(FolioRoutes.editor(-1L))
                },
                onOpenNote = { noteId ->
                    navController.navigate(FolioRoutes.editor(noteId))
                },
                onOpenSettings = {
                    navController.navigate(FolioRoutes.SETTINGS)
                }
            )
        }

        composable(
            route = FolioRoutes.EDITOR_PATTERN,
            arguments = listOf(
                navArgument(FolioRoutes.EDITOR_ARG_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getLong(FolioRoutes.EDITOR_ARG_ID) ?: -1L
            val viewModel: NoteEditorViewModel = viewModel(
                factory = NoteEditorViewModel.Factory(
                    noteId = noteId,
                    noteRepository = appContainer.noteRepository,
                    settingsRepository = appContainer.settingsRepository
                )
            )
            NoteEditorScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(route = FolioRoutes.SETTINGS) {
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    settingsRepository = appContainer.settingsRepository
                )
            )
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
