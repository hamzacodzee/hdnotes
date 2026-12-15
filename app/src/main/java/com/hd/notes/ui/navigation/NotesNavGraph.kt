package com.hd.notes.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hd.notes.domain.repository.NoteRepository
import com.hd.notes.ui.backup.BackupScreen
import com.hd.notes.ui.backup.BackupViewModel
import com.hd.notes.ui.editor.NoteEditorScreen
import com.hd.notes.ui.editor.NoteEditorViewModel
import com.hd.notes.ui.history.VersionHistoryScreen
import com.hd.notes.ui.history.VersionHistoryViewModel
import com.hd.notes.ui.notes.NotesListScreen
import com.hd.notes.ui.notes.NotesListViewModel

private object Routes {
    const val NOTES_LIST = "notes_list"
    const val NOTE_EDITOR = "note_editor/{noteId}"
    const val VERSION_HISTORY = "version_history/{noteId}"
    const val BACKUP_RESTORE = "backup_restore"
    const val KEY_VERSION_RESTORED = "version_restored"

    fun noteEditor(noteId: Long): String = "note_editor/$noteId"
    fun versionHistory(noteId: Long): String = "version_history/$noteId"
}

@Composable
fun NotesNavGraph(
    noteRepository: NoteRepository,
    openNoteId: Long? = null,
    onOpenNoteHandled: () -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    LaunchedEffect(openNoteId) {
        if (openNoteId != null && openNoteId > 0L) {
            navController.popBackStack(Routes.NOTES_LIST, inclusive = false)
            navController.navigate(Routes.noteEditor(openNoteId))
            onOpenNoteHandled()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.NOTES_LIST
    ) {
        composable(Routes.NOTES_LIST) {
            val listViewModel: NotesListViewModel = viewModel(
                factory = NotesListViewModel.Factory(noteRepository)
            )
            NotesListScreen(
                viewModel = listViewModel,
                onCreateNote = {
                    navController.navigate(Routes.noteEditor(0L))
                },
                onOpenNote = { noteId ->
                    navController.navigate(Routes.noteEditor(noteId))
                },
                onOpenBackup = {
                    navController.navigate(Routes.BACKUP_RESTORE)
                }
            )
        }

        composable(
            route = Routes.NOTE_EDITOR,
            arguments = listOf(
                navArgument("noteId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
            val editorViewModel: NoteEditorViewModel = viewModel(
                factory = NoteEditorViewModel.Factory(noteId, noteRepository)
            )
            val versionRestored by backStackEntry.savedStateHandle
                .getStateFlow(Routes.KEY_VERSION_RESTORED, false)
                .collectAsStateWithLifecycle()

            LaunchedEffect(versionRestored) {
                if (versionRestored) {
                    editorViewModel.refreshFromRepository()
                    backStackEntry.savedStateHandle[Routes.KEY_VERSION_RESTORED] = false
                }
            }

            NoteEditorScreen(
                viewModel = editorViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenVersionHistory = { currentId ->
                    navController.navigate(Routes.versionHistory(currentId))
                }
            )
        }

        composable(
            route = Routes.VERSION_HISTORY,
            arguments = listOf(
                navArgument("noteId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
            val historyViewModel: VersionHistoryViewModel = viewModel(
                factory = VersionHistoryViewModel.Factory(noteId, noteRepository)
            )
            VersionHistoryScreen(
                viewModel = historyViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onVersionRestored = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(Routes.KEY_VERSION_RESTORED, true)
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.BACKUP_RESTORE) {
            val backupViewModel: BackupViewModel = viewModel(
                factory = BackupViewModel.Factory(noteRepository)
            )
            BackupScreen(
                viewModel = backupViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
