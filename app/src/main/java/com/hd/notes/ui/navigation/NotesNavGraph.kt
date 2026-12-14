package com.hd.notes.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hd.notes.domain.repository.NoteRepository
import com.hd.notes.ui.editor.NoteEditorScreen
import com.hd.notes.ui.editor.NoteEditorViewModel
import com.hd.notes.ui.notes.NotesListScreen
import com.hd.notes.ui.notes.NotesListViewModel

private object Routes {
    const val NOTES_LIST = "notes_list"
    const val NOTE_EDITOR = "note_editor/{noteId}"
    fun noteEditor(noteId: Long): String = "note_editor/$noteId"
}

@Composable
fun NotesNavGraph(
    noteRepository: NoteRepository,
    navController: NavHostController = rememberNavController()
) {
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
            NoteEditorScreen(
                viewModel = editorViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

